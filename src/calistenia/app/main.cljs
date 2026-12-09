;; CONTRATO DO MÓDULO: interface Reagent (mobile-first) — abas Hoje, Histórico, Progressão, Perfil, Ajustes + Workout
;; - init() -> nil : monta o app em #app, liga o relógio, pede persistência, registra o service worker e sincroniza
;; - treino-gerado : treino do dia (perfil + estilo + equipamento do dia) via domain.geracao
;; - salvar-treino! : grava/atualiza a sessão de hoje (upsert por :id) a partir do rascunho manual
;; - iniciar-workout! : congela a sessão de hoje (id + itens) e abre a tela calistenia.app.workout
;; Estado e relógio: calistenia.app.estado. Regras de negócio: calistenia.domain.*; aqui só orquestração e apresentação.
(ns calistenia.app.main
  (:require [clojure.string :as str]
            [reagent.dom.client :as rdc]
            [calistenia.data.cadeias :refer [cadeias]]
            [calistenia.data.equipamentos :as eq]
            [calistenia.data.estilos :as est]
            [calistenia.domain.geracao :as ger]
            [calistenia.domain.progressao :as prog]
            [calistenia.domain.registro :as reg]
            [calistenia.domain.sequencia :as sq]
            [calistenia.app.desenho :as des]
            [calistenia.app.estado :as e :refer [app agora hoje-iso mudar-estado! sincronizar-agora!]]
            [calistenia.app.presets-view :as pv]
            [calistenia.app.storage :as st]
            [calistenia.app.sync :as sync]
            [calistenia.app.workout :as wk]
            [reagent.core :as r]))

;; ---------- derivações
(defn- sessao-de-hoje [estado]
  (last (filter #(= (hoje-iso) (:data %)) (reg/ativas estado))))

(defn- treino-gerado [{:keys [estado equip-dia]}]
  (ger/gerar-treino {:cadeias cadeias :regras eq/regras :divisoes eq/divisoes
                     :perfil (:perfil estado) :sessoes (:sessoes estado)
                     :equipamentos equip-dia :data (hoje-iso)
                     :estilo (get-in estado [:perfil :estilo])
                     :estilos est/estilos :complementos est/complementos}))

(defn- numero [v]
  (cond (number? v) v
        (string? v) (let [n (js/parseInt v 10)] (when-not (js/isNaN n) n))))

(defn- feitas-do-item [rascunho i item]
  (->> (range (get-in item [:alvo :series]))
       (map #(numero (get-in rascunho [i %] (get-in item [:feitas %]))))
       (remove nil?)
       vec))

(defn- salvar-treino! [base]
  (let [{:keys [rascunho]} @app
        itens (vec (map-indexed #(assoc %2 :feitas (feitas-do-item rascunho %1 %2)) (:itens base)))]
    (mudar-estado! reg/registrar (assoc base :itens itens :atualizado-em (agora)))
    (swap! app assoc :rascunho {})
    (sincronizar-agora!)))

(defn- iniciar-workout! [base]
  (let [n (get-in @app [:estado :perfil :agrupamento] 1)]
    (swap! app assoc :workout (sq/iniciar base n (agora)) :workout-visivel? true)
    (.scrollTo js/window 0 0)))

;; ---------- componentes
(defn- rotulo-alvo [{:keys [unidade alvo]}]
  (str (:series alvo) " × " (:alvo alvo) (if (= unidade :seg) " s" " reps")
       " (mín. " (:minimo alvo) ")"))

(defn- campo-serie [i s item]
  (let [{:keys [rascunho]} @app
        v (get-in rascunho [i s] (get-in item [:feitas s] ""))]
    [:input.serie {:type "number" :inputMode "numeric" :min 0 :value v
                   :aria-label (str "Série " (inc s))
                   :on-change #(swap! app assoc-in [:rascunho i s] (.. % -target -value))}]))

(defn- cartao-item [i item]
  [:section.cartao
   [:h3 (:nome item)
    (when (:complemento item) [:span.etiqueta (name (:categoria item))])]
   [:p.meta (rotulo-alvo item) " · descanso " (or (:descanso item) 90) " s"
    (when (:rebaixado? item) [:span.aviso " · degrau reduzido (falta equipamento)"])]
   [:details [:summary "Como fazer"] [des/cartao-descricao item]]
   [:div.series
    (for [s (range (get-in item [:alvo :series]))]
      ^{:key s} [campo-serie i s item])]])

(defn- chips-equipamento [{:keys [estado equip-dia]}]
  (let [ativos (or equip-dia (get-in estado [:perfil :equipamentos]))]
    [:div.chips
     (for [[k nome] eq/equipamentos]
       ^{:key k}
       [:button.chip {:class (when (contains? ativos k) "on")
                      :aria-pressed (contains? ativos k)
                      :on-click #(swap! app assoc :equip-dia
                                        (if (contains? ativos k) (disj ativos k) (conj ativos k)))}
        nome])]))

(def ^:private grupos [[1 "Solo"] [2 "Pares (bi-set)"] [3 "Trios (tri-set)"]])

(defn- opcoes-treino [perfil salva?]
  (let [estilo (get est/estilos (:estilo perfil) (:forca est/estilos))
        n (:agrupamento perfil)
        mudar #(mudar-estado! reg/atualizar-perfil % (agora))]
    [:details.cartao [:summary (str "Estilo: " (:nome estilo) " · " (some (fn [[k nome]] (when (= k n) nome)) grupos))]
     [:label.linha "Estilo"
      [:select {:value (name (:estilo perfil))
                :on-change #(mudar {:estilo (keyword (.. % -target -value))})}
       (for [k est/ordem-estilos]
         ^{:key k} [:option {:value (name k)} (get-in est/estilos [k :nome])])]]
     [:p.meta (:descricao estilo)]
     [:p.meta "Execução no modo Workout:"]
     [:div.chips
      (for [[k nome] grupos]
        ^{:key k}
        [:button.chip {:class (when (= k n) "on") :aria-pressed (= k n)
                       :on-click #(mudar {:agrupamento k})}
         nome])]
     (when salva? [:p.aviso "Já existe treino salvo hoje: estilo e equipamento novos valem para o próximo."])]))

(defn aba-hoje []
  (let [{:keys [estado workout] :as s} @app
        perfil (:perfil estado)
        equips (or (:equip-dia s) (:equipamentos perfil))
        salva (sessao-de-hoje estado)
        treino (when-not salva (treino-gerado s))
        base (or salva (reg/nova-sessao treino (str (random-uuid)) (agora)))]
    [:div
     [:h2 (str "Treino de " (hoje-iso))]
     (when workout
       [:section.cartao
        [:p "Workout em andamento."]
        [:button.primario {:on-click #(do (swap! app assoc :workout-visivel? true) (.scrollTo js/window 0 0))}
         "Retomar Workout"]])
     [opcoes-treino perfil (some? salva)]
     [:details.cartao [:summary "Equipamentos de hoje"]
      [pv/chips-presets perfil equips #(swap! app assoc :equip-dia %)]
      [chips-equipamento s]
      [pv/form-salvar-preset perfil equips]]
     (when treino
       [:details.cartao [:summary "Aquecimento"]
        [:ul (for [a (:aquecimento treino)] ^{:key a} [:li a])]])
     (when (seq (:sem-opcao treino))
       [:p.aviso "Sem exercício possível com o equipamento atual para: "
        (str/join ", " (map #(get eq/padroes % (name %)) (:sem-opcao treino)))])
     (if (empty? (:itens base))
       [:p "Nada a treinar com este equipamento. Marque mais equipamentos acima."]
       (doall (map-indexed (fn [i item] ^{:key i} [cartao-item i item]) (:itens base))))
     (when (seq (:itens base))
       [:div
        (when-not workout
          [:button.primario {:on-click #(iniciar-workout! base)} "Iniciar Workout"])
        [:button.primario.secundario {:on-click #(salvar-treino! base)}
         (if salva "Atualizar treino" "Salvar treino")]])]))

(defn aba-historico []
  (let [{:keys [estado]} @app
        sessoes (reverse (reg/ativas estado))]
    [:div
     [:h2 "Histórico"]
     (if (empty? sessoes)
       [:p "Nenhum treino registrado ainda."]
       (for [{:keys [id data itens]} sessoes]
         ^{:key id}
         [:section.cartao
          [:h3 data]
          [:ul (for [[i it] (map-indexed vector itens)]
                 ^{:key i}
                 [:li (:nome it) ": " (if (seq (:feitas it)) (str/join " / " (:feitas it)) "—")])]
          [:button.perigo {:on-click #(when (js/confirm "Apagar este treino?")
                                        (mudar-estado! reg/apagar id (agora)))}
           "Apagar"]]))]))

(defn aba-progressao []
  (let [{:keys [estado]} @app
        niveis (prog/niveis cadeias eq/regras (:perfil estado) (:sessoes estado))
        recs (reg/recordes estado)
        n (:sessoes-para-avancar eq/regras)]
    [:div
     [:h2 "Progressão"]
     (for [[cid {:keys [nome degraus]}] (sort-by key cadeias)
           :let [{:keys [idx sucessos]} (get niveis cid)
                 atual (nth degraus idx)
                 prox (get degraus (inc idx))]]
       ^{:key cid}
       [:section.cartao
        [:h3 nome]
        [:p "Degrau " (inc idx) "/" (count degraus) ": " [:strong (:nome atual)]]
        [:p.meta "Meta: " (rotulo-alvo {:unidade (:unidade atual)
                                        :alvo (select-keys atual [:series :alvo :minimo])})
         " · sessões seguidas na meta: " sucessos "/" n
         (when-let [rec (get recs (:id atual))] (str " · recorde: " rec))]
        (when prox [:p.meta "Próximo: " (:nome prox)])])]))

(defn aba-perfil []
  (let [{:keys [estado]} @app
        perfil (:perfil estado)
        aplicar #(mudar-estado! reg/atualizar-perfil {:equipamentos %} (agora))]
    [:div
     [:h2 "Perfil"]
     [:section.cartao
      [:label "Dias de treino por semana "
       [:select {:value (:dias-semana perfil)
                 :on-change #(mudar-estado! reg/atualizar-perfil
                                            {:dias-semana (js/parseInt (.. % -target -value) 10)} (agora))}
        (for [d (sort (keys eq/divisoes))] ^{:key d} [:option {:value d} d])]]]
     [:section.cartao
      [:h3 "Equipamentos disponíveis (padrão)"]
      [pv/chips-presets perfil (:equipamentos perfil) aplicar]
      [:div.chips
       (for [[k nome] eq/equipamentos
             :let [on? (contains? (:equipamentos perfil) k)]]
         ^{:key k}
         [:button.chip {:class (when on? "on") :aria-pressed on?
                        :on-click #(aplicar (if on? (disj (:equipamentos perfil) k) (conj (:equipamentos perfil) k)))}
          nome])]
      [pv/form-salvar-preset perfil (:equipamentos perfil)]]
     [:section.cartao
      [:h3 "Nível inicial por cadeia"]
      (for [[cid {:keys [nome degraus]}] (sort-by key cadeias)]
        ^{:key cid}
        [:label.linha nome
         [:select {:value (get-in perfil [:nivel-inicial cid] 0)
                   :on-change #(mudar-estado! reg/atualizar-perfil
                                              {:nivel-inicial (assoc (:nivel-inicial perfil) cid
                                                                     (js/parseInt (.. % -target -value) 10))}
                                              (agora))}
          (for [[i d] (map-indexed vector degraus)] ^{:key i} [:option {:value i} (:nome d)])]])]
     [:p.meta "Este app não substitui orientação médica ou profissional. Progrida com cautela."]]))

(defn aba-ajustes []
  (let [cfg (or (sync/config) {})
        local (r/atom {:repo (:repo cfg "") :token (:token cfg "")})]
    (fn []
      (let [{:keys [repo token]} @local
            msg (:sync-msg @app)]
        [:div
         [:h2 "Sincronização (GitHub)"]
         [:section.cartao
          [:p.meta "Use um repositório PRIVADO só para os dados e um token fine-grained com permissão "
           "Contents (leitura e escrita) restrita a esse repositório. O token fica apenas neste aparelho."]
          [:label.linha "Repositório (dono/nome)"
           [:input.texto {:type "text" :value repo :autoComplete "off" :placeholder "usuario/calistenia-dados"
                          :on-change #(swap! local assoc :repo (.. % -target -value))}]]
          [:label.linha "Token"
           [:input.texto {:type "password" :value token :autoComplete "off"
                          :on-change #(swap! local assoc :token (.. % -target -value))}]]
          (when (and (seq repo) (not (sync/repo-valido? repo)))
            [:p.aviso "Formato do repositório: dono/nome."])
          [:button.primario {:disabled (not (sync/configurado? @local))
                             :on-click #(do (sync/salvar-config! @local) (sincronizar-agora!))}
           "Salvar e sincronizar"]
          [:p.meta {:role "status"} msg]
          [:button.perigo {:on-click #(do (sync/limpar-config!)
                                          (reset! local {:repo "" :token ""})
                                          (swap! app assoc :sync-msg "Sincronização desligada."))}
           "Remover configuração"]]]))))

(def abas [[:hoje "Hoje" aba-hoje] [:historico "Histórico" aba-historico]
           [:progressao "Progressão" aba-progressao] [:perfil "Perfil" aba-perfil]
           [:ajustes "Ajustes" aba-ajustes]])

(defn raiz []
  (let [{:keys [aba workout workout-visivel?]} @app]
    (if (and workout workout-visivel?)
      [wk/tela]
      [:div
       [:main (let [[_ _ view] (first (filter #(= aba (first %)) abas))] [view])]
       [:nav (for [[k nome _] abas]
               ^{:key k}
               [:button {:class (when (= k aba) "on") :on-click #(swap! app assoc :aba k)} nome])]])))

(defn- registrar-sw! []
  (when (.-serviceWorker js/navigator)
    (-> (.register (.-serviceWorker js/navigator) "./sw.js")
        (.catch (fn [_] nil)))))

(defonce raiz-react (atom nil))

(defn init []
  (let [el (.getElementById js/document "app")]
    (when-not @raiz-react (reset! raiz-react (rdc/create-root el)))
    (rdc/render @raiz-react [raiz])
    (e/iniciar-relogio!)
    (st/pedir-persistencia!)
    (registrar-sw!)
    (sincronizar-agora!)))
