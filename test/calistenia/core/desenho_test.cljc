;; CONTRATO DO MÓDULO: testes de calistenia.core.desenho e das famílias de calistenia.data.poses
;; - segmentos produz 9 ossos + extras e cabeça; todo quadro de toda família é válido (11 pontos em 0..100×0..60)
(ns calistenia.core.desenho-test
  (:require [clojure.test :refer [deftest is]]
            [calistenia.core.desenho :as d]
            [calistenia.data.poses :refer [poses pose-padrao-do-padrao]]))

(deftest segmentos-de-quadro-simples
  (let [p (vec (repeat 11 [10 10]))
        r (d/segmentos {:p (assoc p 0 [20 5]) :extras [[0 54 100 54]]})]
    (is (= 10 (count (:linhas r))))
    (is (= [0 54 100 54] (last (:linhas r))))
    (is (= [20 5 d/raio-cabeca] (:cabeca r)))))

(deftest segmentos-liga-juntas-certas
  (let [p [[1 1] [2 2] [3 3] [4 4] [5 5] [6 6] [7 7] [8 8] [9 9] [10 10] [11 11]]
        linhas (:linhas (d/segmentos {:p p}))]
    (is (= [2 2 7 7] (first linhas)) "pescoço -> quadril")
    (is (= [3 3 4 4] (nth linhas 2)) "cotovelo A -> mão A")))

(deftest quadro-invalido-e-rejeitado
  (is (not (d/quadro-valido? {:p [[1 1]]})))
  (is (not (d/quadro-valido? {:p (vec (repeat 11 [101 5]))})))
  (is (not (d/quadro-valido? {:p (vec (repeat 11 [5 "x"]))}))))

(deftest toda-familia-tem-dois-quadros-validos
  (doseq [[k {:keys [quadros]}] poses]
    (is (= 2 (count quadros)) (str k))
    (is (every? d/quadro-valido? quadros) (str k))))

(deftest fallback-por-padrao-aponta-para-familia-existente
  (is (every? #(contains? poses %) (vals pose-padrao-do-padrao))))
