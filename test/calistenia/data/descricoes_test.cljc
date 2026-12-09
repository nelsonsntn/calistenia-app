;; CONTRATO DO MÓDULO: testes de cobertura de calistenia.data.descricoes e calistenia.domain.descricao
;; - todo degrau e todo complemento tem descrição e pose existente; não há descrições órfãs; fallback funciona
(ns calistenia.data.descricoes-test
  (:require [clojure.test :refer [deftest is]]
            [calistenia.data.cadeias :refer [cadeias]]
            [calistenia.data.descricoes :refer [descricoes]]
            [calistenia.data.estilos :refer [complementos]]
            [calistenia.data.poses :refer [poses]]
            [calistenia.domain.descricao :as dsc]))

(def ids-degraus (set (mapcat #(map :id (:degraus %)) (vals cadeias))))
(def ids-complementos (set (map :id (mapcat val complementos))))

(deftest todo-exercicio-tem-descricao-e-pose
  (doseq [id (concat ids-degraus ids-complementos)
          :let [d (get descricoes id)]]
    (is (some? d) (str "sem descrição: " id))
    (is (seq (:texto d)) (str id))
    (is (contains? poses (:pose d)) (str id " pose inexistente: " (:pose d)))))

(deftest sem-descricoes-orfas
  (is (empty? (remove (into ids-degraus ids-complementos) (keys descricoes)))))

(deftest fallback-para-item-desconhecido-ou-antigo
  (let [r (dsc/descricao-de {:degrau :inexistente/x :padrao :puxar-v})]
    (is (= dsc/texto-generico (:texto r)))
    (is (= :barra (:pose r)))
    (is (= 2 (count (:quadros r)))))
  (is (= :flexao (:pose (dsc/descricao-de {:degrau :inexistente/y})))))

(deftest descricao-de-complemento-e-forca
  (is (= :flexao-parede (:pose (dsc/descricao-de {:degrau :flexao/parede}))))
  (is (= :salto (:pose (dsc/descricao-de {:complemento :comp/agacha-salto})))))
