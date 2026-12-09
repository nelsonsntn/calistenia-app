;; CONTRATO DO MÓDULO: sincronia do estado com um arquivo EDN num repositório GitHub (API de conteúdo)
;; - config() -> {:repo :token}|nil / salvar-config!(cfg) / limpar-config!() : chave própria no localStorage
;; - configurado?(cfg) -> bool ; repo-valido?(str) -> bool (formato dono/repo)
;; - sincronizar!(cfg estado-local) -> Promise<estado-mesclado>
;;     GET treinos.edn -> mesclar (registro/mesclar) -> PUT com sha; em 409/422 refaz 1 vez.
;;     Não grava se nada mudou; recusa sobrescrever arquivo remoto ilegível.
;; O token só trafega no cabeçalho Authorization para api.github.com; nunca em URL, log ou mensagem de erro.
(ns calistenia.app.sync
  (:require [cljs.reader :as reader]
            [calistenia.core.b64 :as b64]
            [calistenia.app.storage :as st]
            [calistenia.domain.registro :as reg]))

(def chave-config "calistenia/sync/v1")
(def api "https://api.github.com")
(def arquivo "treinos.edn")

(defn repo-valido? [s]
  (boolean (and (string? s) (re-matches #"[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+" s))))

(defn config []
  (try (some-> (.getItem js/localStorage chave-config) reader/read-string)
       (catch :default _ nil)))

(defn salvar-config! [cfg]
  (try (.setItem js/localStorage chave-config (pr-str (select-keys cfg [:repo :token]))) true
       (catch :default _ false)))

(defn limpar-config! []
  (try (.removeItem js/localStorage chave-config) (catch :default _ nil)))

(defn configurado? [cfg]
  (boolean (and (repo-valido? (:repo cfg)) (seq (:token cfg)))))

(defn- url [cfg] (str api "/repos/" (:repo cfg) "/contents/" arquivo))

(defn- cabecalhos [cfg]
  #js {"Authorization" (str "Bearer " (:token cfg))
       "Accept" "application/vnd.github+json"
       "X-GitHub-Api-Version" "2022-11-28"
       "Content-Type" "application/json"})

(defn- falha-http [resp]
  (ex-info (str "GitHub respondeu " (.-status resp)) {:status (.-status resp)}))

(defn- buscar [cfg]
  (-> (js/fetch (url cfg) #js {:headers (cabecalhos cfg) :cache "no-store"})
      (.then (fn [resp]
               (cond
                 (= 404 (.-status resp)) nil
                 (not (.-ok resp)) (throw (falha-http resp))
                 :else (.then (.json resp)
                              (fn [^js j]
                                (let [estado (st/desserializar (b64/decodificar (.-content j)))]
                                  (when-not estado
                                    (throw (ex-info "Arquivo remoto ilegível; nada foi sobrescrito" {})))
                                  {:sha (.-sha j) :estado estado}))))))))

(defn- enviar [cfg sha estado]
  (let [corpo (cond-> {:message "sync treinos"
                       :content (b64/codificar (st/serializar estado))}
                sha (assoc :sha sha))]
    (-> (js/fetch (url cfg) #js {:method "PUT" :headers (cabecalhos cfg)
                                 :body (.stringify js/JSON (clj->js corpo))})
        (.then (fn [resp] (when-not (.-ok resp) (throw (falha-http resp))))))))

(defn sincronizar! [cfg estado-local]
  (letfn [(tentar [n]
            (-> (buscar cfg)
                (.then (fn [remoto]
                         (let [mesclado (if remoto (reg/mesclar estado-local (:estado remoto)) estado-local)]
                           (if (and remoto (= mesclado (:estado remoto)))
                             mesclado
                             (-> (enviar cfg (:sha remoto) mesclado)
                                 (.then (fn [_] mesclado)))))))
                (.catch (fn [e]
                          (if (and (zero? n) (#{409 422} (:status (ex-data e))))
                            (tentar 1)
                            (throw e))))))]
    (tentar 0)))
