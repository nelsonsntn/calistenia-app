;; CONTRATO DO MÓDULO: testes de calistenia.domain.registro
;; - registrar/upsert, apagar (tombstone), recordes, mesclar (união + LWW + comutatividade/idempotência)
(ns calistenia.domain.registro-test
  (:require [clojure.test :refer [deftest is]]
            [calistenia.domain.registro :as r]))

(def treino {:data "2026-12-09"
             :itens [{:cadeia :flexao :degrau :flexao/completa :nome "Flexão completa" :unidade :reps
                      :alvo {:series 3 :alvo 12 :minimo 6} :descanso 90}]})

(defn com-feitas [s feitas] (assoc-in s [:itens 0 :feitas] feitas))

(deftest nova-sessao-copia-snapshot
  (let [s (r/nova-sessao treino "id1" 100)]
    (is (= "id1" (:id s)))
    (is (= [] (get-in s [:itens 0 :feitas])))
    (is (= {:series 3 :alvo 12 :minimo 6} (get-in s [:itens 0 :alvo])))
    (is (false? (:apagado? s)))))

(deftest registrar-faz-upsert
  (let [s (r/nova-sessao treino "id1" 100)
        e1 (r/registrar r/estado-vazio s)
        e2 (r/registrar e1 (com-feitas (assoc s :atualizado-em 200) [12 12 12]))]
    (is (= 1 (count (:sessoes e1))))
    (is (= 1 (count (:sessoes e2))))
    (is (= [12 12 12] (get-in e2 [:sessoes 0 :itens 0 :feitas])))
    (is (= [] (:sessoes r/estado-vazio)) "estado original intacto")))

(deftest apagar-usa-tombstone
  (let [e (-> r/estado-vazio (r/registrar (r/nova-sessao treino "id1" 100)) (r/apagar "id1" 300))]
    (is (= 1 (count (:sessoes e))))
    (is (empty? (r/ativas e)))
    (is (= 300 (get-in e [:sessoes 0 :atualizado-em])))))

(deftest recordes-por-degrau
  (let [e (-> r/estado-vazio
              (r/registrar (com-feitas (r/nova-sessao treino "a" 1) [10 9 8]))
              (r/registrar (com-feitas (r/nova-sessao (assoc treino :data "2026-12-10") "b" 2) [12 11 11])))]
    (is (= {:flexao/completa 12} (r/recordes e)))))

(deftest perfil-atualiza-com-carimbo
  (let [e (r/atualizar-perfil r/estado-vazio {:dias-semana 4} 500)]
    (is (= 4 (get-in e [:perfil :dias-semana])))
    (is (= 500 (get-in e [:perfil :atualizado-em])))))

(deftest mesclar-uniao-e-lww
  (let [s  (r/nova-sessao treino "id1" 100)
        pc (r/registrar r/estado-vazio s)
        cel (-> r/estado-vazio
                (r/registrar (com-feitas (assoc s :atualizado-em 200) [12 12 12]))
                (r/registrar (r/nova-sessao (assoc treino :data "2026-12-11") "id2" 150))
                (r/atualizar-perfil {:dias-semana 4} 400))
        m (r/mesclar pc cel)]
    (is (= ["id1" "id2"] (mapv :id (:sessoes m))))
    (is (= [12 12 12] (get-in m [:sessoes 0 :itens 0 :feitas])) "versão mais nova vence")
    (is (= 4 (get-in m [:perfil :dias-semana])))
    (is (= m (r/mesclar cel pc)) "comutativa")
    (is (= m (r/mesclar m m)) "idempotente")))

(deftest mesclar-propaga-apagado
  (let [s (r/nova-sessao treino "id1" 100)
        a (r/registrar r/estado-vazio s)
        b (r/apagar a "id1" 900)]
    (is (empty? (r/ativas (r/mesclar a b))))))
