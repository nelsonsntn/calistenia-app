;; CONTRATO DO MÓDULO: estado global da UI (átomo Reagent), relógio e sincronização — única fronteira impura do app
;; Átomo `app`: {:estado <registro> :aba kw :rascunho {idx {serie "texto"}} :equip-dia set|nil
;;               :workout <estado de sequencia>|nil :workout-visivel? bool :sync-msg str}
;; - app, relogio(atom ms)          : estado e relógio reativo (tique de 250 ms enquanto o app está aberto)
;; - hoje-iso() -> "YYYY-MM-DD" ; agora() -> ms ; dois(n)
;; - mudar-estado!(f & args)        : aplica f ao :estado e grava em localStorage
;; - sincronizar-agora!             : GET/mescla/PUT via calistenia.app.sync; completa o perfil mesclado
;; - iniciar-relogio!               : liga o tique; ao vencer o descanso do workout, vibra e libera o próximo passo
;; Persistência da UI (:equip-dia :rascunho :workout) é automática por add-watch, só neste aparelho.
(ns calistenia.app.estado
  (:require [reagent.core :as r]
            [calistenia.domain.registro :as reg]
            [calistenia.domain.sequencia :as sq]
            [calistenia.app.storage :as st]
            [calistenia.app.sync :as sync]))

(def chaves-ui [:equip-dia :rascunho :workout])

(defonce app
  (let [ui (st/carregar-ui)]
    (r/atom {:estado (or (st/carregar) reg/estado-vazio)
             :aba :hoje
             :rascunho (:rascunho ui {})
             :equip-dia (:equip-dia ui)
             :workout (:workout ui)
             :workout-visivel? (some? (:workout ui))})))

(defonce _persistir-ui
  (add-watch app ::ui
             (fn [_ _ velho novo]
               (when (not= (select-keys velho chaves-ui) (select-keys novo chaves-ui))
                 (st/salvar-ui! novo)))))

;; ---------- relógio/ids (impuros, isolados aqui)
(defn dois [n] (if (< n 10) (str "0" n) (str n)))

(defn hoje-iso []
  (let [d (js/Date.)]
    (str (.getFullYear d) "-" (dois (inc (.getMonth d))) "-" (dois (.getDate d)))))

(defn agora [] (.now js/Date))

(defonce relogio (r/atom (agora)))

(defn vibrar! []
  (when (.-vibrate js/navigator)
    (.vibrate js/navigator (clj->js [200 100 200]))))

(defn tique! []
  (let [t (agora)
        w (:workout @app)]
    (reset! relogio t)
    (when (and w (sq/descanso-vencido? w t))
      (swap! app update :workout sq/pular-descanso)
      (vibrar!))))

(defonce ^:private intervalo (atom nil))

(defn iniciar-relogio! []
  (when-not @intervalo
    (reset! intervalo (js/setInterval tique! 250))
    (.addEventListener js/document "visibilitychange" tique!)))

;; ---------- estado de treino
(defn mudar-estado! [f & args]
  (swap! app update :estado #(apply f % args))
  (st/salvar! (:estado @app)))

(defn- mensagem-erro [e]
  (let [status (:status (ex-data e))]
    (cond
      (#{401 403} status) "Token sem permissão ou expirado."
      (= 404 status) "Repositório não encontrado (confira o nome e o acesso do token)."
      status (str "GitHub respondeu " status ".")
      (ex-message e) (ex-message e)
      :else "Sem conexão. Os dados continuam salvos neste aparelho.")))

(defn sincronizar-agora! []
  (let [cfg (sync/config)]
    (when (sync/configurado? cfg)
      (swap! app assoc :sync-msg "Sincronizando…")
      (-> (sync/sincronizar! cfg (:estado @app))
          (.then (fn [mesclado]
                   (let [final (reg/completar-perfil (reg/mesclar (:estado @app) mesclado))]
                     (swap! app assoc :estado final :sync-msg "Sincronizado.")
                     (st/salvar! final))))
          (.catch (fn [e] (swap! app assoc :sync-msg (str "Falha: " (mensagem-erro e)))))))))
