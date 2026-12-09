;; CONTRATO DO MÓDULO: testes de calistenia.domain.presets e registro/completar-perfil
;; - embutidos válidos, salvar/remover preset do usuário, embutidos imutáveis, perfil antigo ganha defaults
(ns calistenia.domain.presets-test
  (:require [clojure.test :refer [deftest is]]
            [calistenia.data.equipamentos :as eq]
            [calistenia.data.presets :refer [presets-embutidos]]
            [calistenia.domain.presets :as p]
            [calistenia.domain.registro :as r]))

(deftest embutidos-usam-equipamentos-validos
  (doseq [[id {:keys [nome equipamentos]}] presets-embutidos]
    (is (seq nome) (str id))
    (is (seq equipamentos) (str id))
    (is (every? #(contains? eq/equipamentos %) equipamentos) (str id))))

(deftest todos-lista-embutidos-depois-usuario
  (let [perfil (p/salvar-preset {} "Academia do prédio" #{:chao :barra-fixa} "p-1")
        xs (p/todos perfil)]
    (is (= (count presets-embutidos) (count (filter :embutido? xs))))
    (is (= "p-1" (:id (last xs))))
    (is (false? (:embutido? (last xs))))))

(deftest salvar-e-buscar
  (let [perfil (p/salvar-preset {} "  Sala  " #{:chao :parede} "p-2")]
    (is (= #{:chao :parede} (p/equipamentos-do-preset perfil "p-2")))
    (is (= "Sala" (:nome (p/buscar perfil "p-2"))) "nome aparado")
    (is (= #{:chao} (p/equipamentos-do-preset perfil :so-chao)))))

(deftest entradas-invalidas-nao-alteram
  (is (= {} (p/salvar-preset {} "   " #{:chao} "p-3")))
  (is (= {} (p/salvar-preset {} "x" #{} "p-3")))
  (is (= {} (p/salvar-preset {} "Roubo" #{:chao} :so-chao)) "não sobrescreve embutido"))

(deftest remover-so-do-usuario
  (let [perfil (-> {} (p/salvar-preset "A" #{:chao} "p-1") (p/salvar-preset "B" #{:chao} "p-2"))]
    (is (= ["p-2"] (keys (:presets (p/remover-preset perfil "p-1")))))
    (is (= perfil (p/remover-preset perfil :so-chao)) "embutido não está em :presets")))

(deftest completar-perfil-preenche-chaves-novas
  (let [antigo {:perfil {:dias-semana 4 :equipamentos #{:chao} :nivel-inicial {:flexao 2} :atualizado-em 9}
                :sessoes []}
        novo (r/completar-perfil antigo)]
    (is (= 4 (get-in novo [:perfil :dias-semana])) "não sobrescreve o que existe")
    (is (= {:flexao 2} (get-in novo [:perfil :nivel-inicial])))
    (is (= :forca (get-in novo [:perfil :estilo])))
    (is (= 1 (get-in novo [:perfil :agrupamento])))
    (is (= {} (get-in novo [:perfil :presets])))
    (is (= novo (r/completar-perfil novo)) "idempotente")))

(deftest nova-sessao-guarda-campos-do-workout
  (let [treino {:data "2026-12-09"
                :itens [{:cadeia :flexao :degrau :flexao/completa :nome "x" :unidade :reps :padrao :empurrar-h
                         :slot :empurrar-h :tempo "lento" :descanso 90 :alvo {:series 3 :alvo 12 :minimo 6}}
                        {:complemento :comp/cobra :categoria :flexibilidade :nome "c" :unidade :seg :padrao :core
                         :slot :core :descanso 30 :alvo {:series 2 :alvo 30 :minimo 15}}]}
        s (r/nova-sessao treino "id" 1)]
    (is (= [:empurrar-h :core] (map :padrao (:itens s))))
    (is (= [:empurrar-h :core] (map :slot (:itens s))))
    (is (= :comp/cobra (get-in s [:itens 1 :complemento])))
    (is (= "lento" (get-in s [:itens 0 :tempo])))
    (is (= [[] []] (map :feitas (:itens s))))))
