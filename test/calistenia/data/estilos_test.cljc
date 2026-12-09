;; CONTRATO DO MÓDULO: testes de integridade de calistenia.data.estilos (complementos e estilos)
;; - ids únicos, equipamentos válidos, metas coerentes, categorias referenciadas existem, cada padrão tem opção só com chão
;; - cadeias de core: 3 valências, ids únicos e todas começam sem equipamento
(ns calistenia.data.estilos-test
  (:require [clojure.test :refer [deftest is testing]]
            [calistenia.data.cadeias :refer [cadeias]]
            [calistenia.data.equipamentos :as eq]
            [calistenia.data.estilos :refer [complementos estilos ordem-estilos]]))

(def todos (distinct (mapcat val complementos)))

(deftest ids-de-complemento-unicos
  (is (= (count todos) (count (set (map :id todos))))))

(deftest complementos-bem-formados
  (doseq [c todos]
    (testing (str (:id c))
      (is (#{:mobilidade :flexibilidade :potencia} (:categoria c)))
      (is (#{:reps :seg} (:unidade c)))
      (is (< 0 (get-in c [:alvo :minimo]) (get-in c [:alvo :alvo])))
      (is (pos? (get-in c [:alvo :series])))
      (is (pos? (:descanso c)))
      (is (every? #(contains? eq/equipamentos %) (apply concat (:requer c)))))))

(deftest padroes-dos-complementos-existem
  (is (every? #(contains? eq/padroes %) (keys complementos))))

(deftest estilos-referenciam-categorias-existentes
  (let [cats (set (map :categoria todos))]
    (doseq [[k e] estilos]
      (is (every? cats (concat (:antes e) (:depois e))) (str k))
      (is (contains? e :forca?) (str k)))
    (is (= (set ordem-estilos) (set (keys estilos))))))

(deftest cada-categoria-usada-tem-opcao-so-com-chao-em-todo-padrao-do-estilo
  (doseq [[k e] estilos
          :when (not (:forca? e))
          padrao (keys eq/padroes)
          cat (concat (:antes e))]
    (is (some #(and (= cat (:categoria %)) (some #{#{:chao}} (:requer %))) (get complementos padrao))
        (str k " " padrao " " cat))))

(def core-novas [:core-anti-extensao :core-anti-rotacao :core-anti-lateral])

(deftest tres-valencias-de-core
  (is (= #{:anti-extensao :anti-rotacao :anti-lateral}
         (set (map #(get-in cadeias [% :valencia]) core-novas))))
  (doseq [cid core-novas :let [c (cadeias cid)]]
    (is (= :core (:padrao c)))
    (is (>= (count (:degraus c)) 5))
    (is (some #{#{:chao}} (-> c :degraus first :requer)) (str cid " começa só com chão"))))
