;; CONTRATO DO MÓDULO: testes de calistenia.domain.geracao
;; - respeita equipamento do dia, rebaixa sem subir, é determinístico, rotaciona a divisão
(ns calistenia.domain.geracao-test
  (:require [clojure.test :refer [deftest is testing]]
            [calistenia.data.cadeias :refer [cadeias]]
            [calistenia.data.equipamentos :refer [regras divisoes]]
            [calistenia.domain.geracao :as g]
            [calistenia.domain.progressao :as p]))

(defn ctx [& {:as extra}]
  (merge {:cadeias cadeias :regras regras :divisoes divisoes
          :perfil {:dias-semana 3 :equipamentos #{:chao} :nivel-inicial {}}
          :sessoes [] :data "2026-12-09"}
         extra))

(defn degraus-ok? [treino equips]
  (every? (fn [{:keys [cadeia degrau]}]
            (let [d (first (filter #(= degrau (:id %)) (get-in cadeias [cadeia :degraus])))]
              (p/executavel? d equips)))
          (:itens treino)))

(deftest so-chao-gera-itens-executaveis
  (let [t (g/gerar-treino (ctx))]
    (is (seq (:itens t)))
    (is (degraus-ok? t #{:chao}))
    (is (every? #{:flexao :agachamento :core :empurrar-vertical :ponte} (map :cadeia (:itens t))))
    (testing "padrões sem opção são reportados, não ignorados em silêncio"
      (is (seq (:sem-opcao t))))))

(deftest equipamento-do-dia-sobrepoe-perfil
  (let [casa (g/gerar-treino (ctx))
        parque (g/gerar-treino (ctx :equipamentos #{:chao :barra-fixa :barra-baixa :paralelas}))]
    (is (degraus-ok? parque #{:chao :barra-fixa :barra-baixa :paralelas}))
    (is (> (count (:itens parque)) (count (:itens casa))))))

(deftest deterministico
  (is (= (g/gerar-treino (ctx)) (g/gerar-treino (ctx)))))

(deftest rotaciona-dia-pela-contagem-de-sessoes
  (let [s (fn [id] {:id id :data "2026-01-01" :apagado? false :itens []})
        d0 (:dia (g/gerar-treino (ctx)))
        d1 (:dia (g/gerar-treino (ctx :sessoes [(s "a")])))
        d3 (:dia (g/gerar-treino (ctx :sessoes [(s "a") (s "b") (s "c")])))
        apagadas (:dia (g/gerar-treino (ctx :sessoes [(assoc (s "a") :apagado? true)])))]
    (is (= [0 1 0 0] [d0 d1 d3 apagadas]))))

(defn item-da [t cadeia] (first (filter #(= cadeia (:cadeia %)) (:itens t))))

(deftest rebaixa-quando-falta-equipamento
  (let [perfil {:dias-semana 3 :equipamentos #{:chao} :nivel-inicial {:puxada-horizontal 2}}
        t (g/gerar-treino (ctx :perfil perfil :equipamentos #{:barra-baixa}))
        remada (item-da t :puxada-horizontal)]
    (is (= :remada/padrao (:degrau remada)) "pés elevados exige banco; cai para o degrau abaixo")
    (is (true? (:rebaixado? remada)))))

(deftest nunca-sobe-nem-inventa-degrau
  (let [perfil {:dias-semana 3 :equipamentos #{:chao} :nivel-inicial {:flexao 1}}
        sem-apoio (g/gerar-treino (ctx :perfil perfil))
        com-banco (g/gerar-treino (ctx :perfil perfil :equipamentos #{:chao :banco}))]
    (is (nil? (item-da sem-apoio :flexao)) "só chão e nível 1: não pula para joelhos (acima)")
    (is (some #{:empurrar-h} (:sem-opcao sem-apoio)))
    (is (= :flexao/inclinada (:degrau (item-da com-banco :flexao))))
    (is (false? (:rebaixado? (item-da com-banco :flexao))))))

(deftest dias-invalidos-usam-tres
  (is (some? (g/gerar-treino (ctx :perfil {:dias-semana 9 :equipamentos #{:chao}})))))
