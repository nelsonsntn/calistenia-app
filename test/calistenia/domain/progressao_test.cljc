;; CONTRATO DO MÓDULO: testes de calistenia.domain.progressao
;; - executavel?, degrau-executavel (fallback nunca sobe), resultado-item, niveis (avançar/recuar/ignorar apagadas)
(ns calistenia.domain.progressao-test
  (:require [clojure.test :refer [deftest is testing]]
            [calistenia.data.cadeias :refer [cadeias]]
            [calistenia.data.equipamentos :refer [regras]]
            [calistenia.domain.progressao :as p]))

(def degraus-flexao (get-in cadeias [:flexao :degraus]))
(def alvo3x12 {:series 3 :alvo 12 :minimo 6})

(defn item [degrau feitas] {:cadeia :flexao :degrau degrau :alvo alvo3x12 :feitas feitas})
(defn sessao [id data it & {:keys [apagado?]}] {:id id :data data :apagado? (boolean apagado?) :itens [it]})

(deftest executavel
  (let [d {:requer [#{:barra-baixa} #{:argolas :banco}]}]
    (is (p/executavel? d #{:barra-baixa}))
    (is (p/executavel? d #{:argolas :banco :chao}))
    (is (not (p/executavel? d #{:argolas})))
    (is (not (p/executavel? d #{:chao})))))

(deftest fallback-nunca-sobe
  (testing "devolve o maior degrau executável <= idx"
    (is (= 3 (p/degrau-executavel degraus-flexao 3 #{:chao})))
    (is (= 2 (p/degrau-executavel degraus-flexao 2 #{:chao})))
    (is (= 1 (p/degrau-executavel degraus-flexao 1 #{:chao :banco})))
    (is (= 0 (p/degrau-executavel degraus-flexao 1 #{:parede})))
    (is (nil? (p/degrau-executavel degraus-flexao 1 #{:barra-fixa}))))
  (testing "índice acima do topo é limitado"
    (is (= 8 (p/degrau-executavel degraus-flexao 99 #{:chao})))))

(deftest resultado
  (is (= :sucesso (p/resultado-item (item :x [12 12 12]))))
  (is (= :sucesso (p/resultado-item (item :x [15 13 12 5]))))
  (is (= :neutro (p/resultado-item (item :x [12 10 8]))))
  (is (= :falha (p/resultado-item (item :x [5 4 3]))))
  (is (= :neutro (p/resultado-item (item :x []))) "não realizado não é falha"))

(deftest nao-realizado-nao-regride-nem-quebra-sequencia
  (let [vazio (fn [id d] (sessao id d (item :flexao/completa [])))
        ok    (fn [id d] (sessao id d (item :flexao/completa [12 12 12])))
        nivel (fn [ss] (:idx (get (p/niveis cadeias regras {:nivel-inicial {:flexao 3}} ss) :flexao)))]
    (is (= 3 (nivel [(vazio "a" "1") (vazio "b" "2") (vazio "c" "3")])) "três treinos pulados: sem regressão")
    (is (= 4 (nivel [(ok "a" "1") (vazio "b" "2") (ok "c" "3")])) "pulado no meio mantém a sequência")))

(def perfil {:nivel-inicial {:flexao 3}})
(defn nivel [sessoes] (get (p/niveis cadeias regras perfil sessoes) :flexao))

(deftest niveis-avanca-apos-duas-sucesso
  (let [s1 (sessao "a" "2026-01-01" (item :flexao/completa [12 12 12]))
        s2 (sessao "b" "2026-01-03" (item :flexao/completa [13 12 12]))]
    (is (= 3 (:idx (nivel [s1]))))
    (is (= 4 (:idx (nivel [s1 s2]))))
    (is (= 4 (:idx (nivel [s2 s1]))) "ordem de entrada não importa")))

(deftest niveis-recua-apos-duas-falhas
  (let [s1 (sessao "a" "2026-01-01" (item :flexao/completa [4 3 3]))
        s2 (sessao "b" "2026-01-03" (item :flexao/completa [5 4 2]))]
    (is (= 3 (:idx (nivel [s1]))))
    (is (= 2 (:idx (nivel [s1 s2]))))))

(deftest neutro-quebra-sequencia
  (let [s1 (sessao "a" "2026-01-01" (item :flexao/completa [12 12 12]))
        s2 (sessao "b" "2026-01-03" (item :flexao/completa [10 9 8]))
        s3 (sessao "c" "2026-01-05" (item :flexao/completa [12 12 12]))]
    (is (= 3 (:idx (nivel [s1 s2 s3]))))))

(deftest ignora-apagadas-e-degrau-diferente
  (let [s1 (sessao "a" "2026-01-01" (item :flexao/completa [12 12 12]))
        s2 (sessao "b" "2026-01-03" (item :flexao/completa [12 12 12]) :apagado? true)
        s3 (sessao "c" "2026-01-05" (item :flexao/joelhos [12 12 12]))]
    (is (= 3 (:idx (nivel [s1 s2]))))
    (is (= 3 (:idx (nivel [s1 s3]))) "item de outro degrau não conta e zera a sequência")))

(deftest limites-da-cadeia
  (let [ultimo (dec (count degraus-flexao))
        perfil-topo {:nivel-inicial {:flexao ultimo}}
        s (fn [id d] (sessao id d (assoc (item :flexao/uma-mao [5 5 5]) :alvo {:series 3 :alvo 5 :minimo 2})))]
    (is (= ultimo (-> (p/niveis cadeias regras perfil-topo [(s "a" "1") (s "b" "2") (s "c" "3")]) :flexao :idx))))
  (is (= 0 (-> (p/niveis cadeias regras {:nivel-inicial {:flexao -5}} []) :flexao :idx))))
