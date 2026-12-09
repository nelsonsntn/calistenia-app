;; CONTRATO DO MÓDULO: testes de integridade dos dados estáticos (cadeias/equipamentos)
;; - verifica ids únicos, equipamentos válidos, metas coerentes e cobertura de padrões da divisão
(ns calistenia.data.cadeias-test
  (:require [clojure.test :refer [deftest is testing]]
            [calistenia.data.cadeias :refer [cadeias]]
            [calistenia.data.equipamentos :as eq]))

(def todos-degraus (mapcat :degraus (vals cadeias)))

(deftest ids-unicos
  (is (= (count todos-degraus) (count (set (map :id todos-degraus))))))

(deftest equipamentos-validos
  (doseq [d todos-degraus, alt (:requer d), e alt]
    (is (contains? eq/equipamentos e) (str (:id d) " usa equipamento desconhecido " e))))

(deftest metas-coerentes
  (doseq [d todos-degraus]
    (testing (str (:id d))
      (is (#{:reps :seg} (:unidade d)))
      (is (seq (:requer d)))
      (is (pos? (:series d)))
      (is (< 0 (:minimo d) (:alvo d))))))

(deftest cadeias-basicas-comecam-sem-equipamento
  (doseq [[cid c] cadeias
          :when (#{:flexao :agachamento :ponte :empurrar-vertical} cid)]
    (is (some #{#{:chao} #{:parede}} (-> c :degraus first :requer))
        (str cid " deve começar executável sem equipamento"))))

(deftest padroes-da-divisao-existem
  (let [padroes-cadeias (set (map :padrao (vals cadeias)))]
    (doseq [[_ dias] eq/divisoes, dia dias, p dia]
      (is (contains? padroes-cadeias p) (str "padrão sem cadeia: " p)))))
