;; CONTRATO DO MÓDULO: testes de calistenia.app.sync com fetch simulado (sem rede)
;; - 404 cria o arquivo; remoto diferente mescla e envia com sha; 409 refaz uma vez;
;;   remoto ilegível não é sobrescrito; sem mudanças não grava; config valida o repositório
(ns calistenia.app.sync-test
  (:require [clojure.test :refer [deftest is async]]
            [calistenia.core.b64 :as b64]
            [calistenia.app.storage :as st]
            [calistenia.app.sync :as sync]
            [calistenia.domain.registro :as reg]))

(def cfg {:repo "dono/dados" :token "t0ken"})
(defn sessao [id t] {:id id :data "2026-12-09" :atualizado-em t :apagado? false :itens [] :notas ""})
(defn estado [& ss] (assoc reg/estado-vazio :sessoes (vec ss)))

(defn resposta [status corpo]
  #js {:status status :ok (<= 200 status 299) :json (fn [] (js/Promise.resolve corpo))})

(defn arquivo-remoto [texto sha]
  (resposta 200 #js {:sha sha :content (b64/codificar texto)}))

;; roteiro: respostas consumidas em ordem; registra as chamadas em `chamadas`
(defn simular! [roteiro chamadas]
  (let [fila (atom roteiro)]
    (set! js/fetch
          (fn [url opts]
            (swap! chamadas conj {:url url :metodo (or (.-method opts) "GET")
                                  :corpo (when (.-body opts) (js->clj (.parse js/JSON (.-body opts))))
                                  :auth (aget (.-headers opts) "Authorization")})
            (let [r (first @fila)] (swap! fila rest) (js/Promise.resolve r))))))

(deftest repo-valido
  (is (sync/repo-valido? "dono/dados"))
  (is (not (sync/repo-valido? "dono")))
  (is (not (sync/repo-valido? "../x/y/z")))
  (is (not (sync/repo-valido? nil)))
  (is (sync/configurado? cfg))
  (is (not (sync/configurado? {:repo "dono/dados" :token ""}))))

(deftest cria-arquivo-quando-404
  (async done
    (let [ch (atom [])]
      (simular! [(resposta 404 #js {}) (resposta 201 #js {})] ch)
      (-> (sync/sincronizar! cfg (estado (sessao "a" 1)))
          (.then (fn [m]
                   (is (= ["a"] (mapv :id (:sessoes m))))
                   (is (= ["GET" "PUT"] (mapv :metodo @ch)))
                   (is (nil? (get-in (second @ch) [:corpo "sha"])))
                   (is (= "Bearer t0ken" (:auth (first @ch))))
                   (is (not (re-find #"t0ken" (:url (first @ch)))) "token nunca na URL")
                   (done)))))))

(deftest mescla-e-envia-com-sha
  (async done
    (let [ch (atom [])
          remoto (estado (sessao "b" 5))]
      (simular! [(arquivo-remoto (st/serializar remoto) "sha1") (resposta 200 #js {})] ch)
      (-> (sync/sincronizar! cfg (estado (sessao "a" 1)))
          (.then (fn [m]
                   (is (= ["a" "b"] (mapv :id (:sessoes m))))
                   (is (= "sha1" (get-in (second @ch) [:corpo "sha"])))
                   (let [enviado (st/desserializar (b64/decodificar (get-in (second @ch) [:corpo "content"])))]
                     (is (= m enviado)))
                   (done)))))))

(deftest refaz-uma-vez-em-409
  (async done
    (let [ch (atom [])
          r (estado (sessao "b" 5))]
      (simular! [(arquivo-remoto (st/serializar r) "s1") (resposta 409 #js {})
                 (arquivo-remoto (st/serializar r) "s2") (resposta 200 #js {})] ch)
      (-> (sync/sincronizar! cfg (estado (sessao "a" 1)))
          (.then (fn [_]
                   (is (= ["GET" "PUT" "GET" "PUT"] (mapv :metodo @ch)))
                   (is (= "s2" (get-in (nth @ch 3) [:corpo "sha"])))
                   (done)))))))

(deftest nao-sobrescreve-remoto-ilegivel
  (async done
    (let [ch (atom [])]
      (simular! [(arquivo-remoto "isto não é edn {{{" "s1")] ch)
      (-> (sync/sincronizar! cfg (estado (sessao "a" 1)))
          (.then (fn [_] (is false "deveria rejeitar") (done))
                 (fn [_] (is (= ["GET"] (mapv :metodo @ch))) (done)))))))

(deftest sem-mudanca-nao-grava
  (async done
    (let [ch (atom [])
          e (estado (sessao "a" 1))]
      (simular! [(arquivo-remoto (st/serializar e) "s1")] ch)
      (-> (sync/sincronizar! cfg e)
          (.then (fn [m] (is (= e m)) (is (= ["GET"] (mapv :metodo @ch))) (done)))))))

(deftest erro-401-propaga-status
  (async done
    (let [ch (atom [])]
      (simular! [(resposta 401 #js {})] ch)
      (-> (sync/sincronizar! cfg (estado))
          (.then (fn [_] (is false) (done))
                 (fn [e] (is (= 401 (:status (ex-data e)))) (done)))))))
