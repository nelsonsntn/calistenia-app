;; CONTRATO DO MÓDULO: persistência local do estado (localStorage, EDN) — única fronteira de I/O do estado
;; - carregar()       -> estado|nil : lê e valida (mapa com :perfil e :sessoes); nil se ausente/corrompido
;; - salvar!(estado)  -> bool       : grava; false se o armazenamento falhar (modo privado, cota)
;; - serializar(estado) -> str / desserializar(str) -> estado|nil : EDN seguro (cljs.reader, sem eval)
;; Nunca guarda token aqui; token fica em calistenia.app.sync (chave própria).
(ns calistenia.app.storage
  (:require [cljs.reader :as reader]))

(def chave "calistenia/estado/v1")

(defn serializar [estado] (pr-str estado))

(defn desserializar [texto]
  (try
    (let [e (reader/read-string texto)]
      (when (and (map? e) (map? (:perfil e)) (sequential? (:sessoes e)))
        e))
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
