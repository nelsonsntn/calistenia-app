;; CONTRATO DO MÓDULO: persistência local (localStorage, EDN) — única fronteira de I/O do estado e da UI
;; Estado de treino (sincronizável):
;; - carregar()       -> estado|nil : lê, valida (mapa com :perfil e :sessoes) e completa chaves novas do perfil
;; - salvar!(estado)  -> bool       : grava; false se o armazenamento falhar (modo privado, cota)
;; - serializar(estado) -> str / desserializar(str) -> estado|nil : EDN seguro (cljs.reader, sem eval)
;; Estado de UI (SÓ neste aparelho, nunca sincroniza; chave própria):
;; - carregar-ui()    -> {:equip-dia set|nil :rascunho map :workout map|nil} ; {} se ausente/corrompido
;; - salvar-ui!(ui)   -> bool ; desserializar-ui(str) -> map (descarta campos com formato inválido)
;; - pedir-persistencia!() -> nil : pede ao navegador para não apagar o armazenamento (best-effort)
;; Nunca guarda token aqui; token fica em calistenia.app.sync (chave própria).
(ns calistenia.app.storage
  (:require [cljs.reader :as reader]
            [calistenia.domain.registro :as reg]))

(def chave "calistenia/estado/v1")
(def chave-ui "calistenia/ui/v1")

(defn serializar [estado] (pr-str estado))

(defn desserializar [texto]
  (try
    (let [e (reader/read-string texto)]
      (when (and (map? e) (map? (:perfil e)) (sequential? (:sessoes e)))
        (reg/completar-perfil e)))
    (catch :default _ nil)))

(defn carregar []
  (try
    (some-> (.getItem js/localStorage chave) desserializar)
    (catch :default _ nil)))

(defn salvar! [estado]
  (try
    (.setItem js/localStorage chave (serializar estado))
    true
    (catch :default _ false)))

;; ---------- UI local
(defn- workout-valido? [w]
  (and (map? w) (map? (:sessao w)) (vector? (:passos w)) (vector? (:blocos w))
       (integer? (:atual w)) (map? (:reps w))))

(defn desserializar-ui [texto]
  (try
    (let [u (reader/read-string texto)]
      (if (map? u)
        (cond-> {}
          (set? (:equip-dia u))        (assoc :equip-dia (:equip-dia u))
          (map? (:rascunho u))         (assoc :rascunho (:rascunho u))
          (workout-valido? (:workout u)) (assoc :workout (:workout u)))
        {}))
    (catch :default _ {})))

(defn carregar-ui []
  (try
    (if-let [t (.getItem js/localStorage chave-ui)] (desserializar-ui t) {})
    (catch :default _ {})))

(defn salvar-ui! [ui]
  (try
    (.setItem js/localStorage chave-ui (pr-str (select-keys ui [:equip-dia :rascunho :workout])))
    true
    (catch :default _ false)))

(defn pedir-persistencia! []
  (try
    (when-let [s (.-storage js/navigator)]
      (when (.-persist s) (.persist s)))
    nil
    (catch :default _ nil)))
