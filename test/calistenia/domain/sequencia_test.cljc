;; CONTRATO DO MÓDULO: testes de calistenia.domain.sequencia
;; - agrupamento solo/par/trio (antagonistas, sobra, :slot indivisível), ordem e descansos dos passos,
;;   máquina de estado (registrar, descanso por timestamp, ajustar, pular, terminar), conversão para :feitas
(ns calistenia.domain.sequencia-test
  (:require [clojure.test :refer [deftest is testing]]
            [calistenia.domain.sequencia :as sq]))

(defn item [padrao & {:as extra}]
  (merge {:padrao padrao :unidade :reps :alvo {:series 3 :alvo 10 :minimo 5} :descanso 90} extra))

(def itens [(item :empurrar-h) (item :empurrar-v) (item :puxar-h) (item :pernas) (item :core)])

(deftest solo-um-por-bloco
  (is (= [[0] [1] [2] [3] [4]] (sq/agrupar itens 1))))

(deftest pares-preferem-antagonistas
  (let [b (sq/agrupar itens 2)]
    (is (= [[0 2] [1 3] [4]] b) "empurrar+puxar; empurrar-v + inferior; sobra sozinha")
    (is (= (range 5) (sort (apply concat b))) "todo item aparece uma vez")))

(deftest triplos-sem-repetir-classe-quando-possivel
  (let [b (sq/agrupar itens 3)]
    (is (= [[0 2 3] [1 4]] b))
    (is (every? #(<= (count %) 3) b))))

(deftest slot-nao-se-separa
  (let [its [(item :empurrar-h :slot :a) (item :empurrar-h :slot :a :complemento :x)
             (item :puxar-h :slot :b) (item :puxar-h :slot :b :complemento :y)]]
    (is (= [[0 1] [2 3]] (sq/agrupar its 2)))
    (is (= [[0 1] [2 3]] (sq/agrupar its 3)) "unidade de 2 não cabe na folga 1: cada uma fica em seu bloco")))

(deftest passos-solo-descanso-cheio-e-ultimo-zero
  (let [ps (sq/passos [(item :core)] [[0]])]
    (is (= 3 (count ps)))
    (is (= [90 90 0] (map :descanso-apos ps)))))

(deftest passos-par-alternam-com-transicao
  (let [its [(item :empurrar-h) (item :puxar-h :descanso 120)]
        ps  (sq/passos its [[0 1]])]
    (is (= [[0 0] [1 0] [0 1] [1 1] [0 2] [1 2]] (map (juxt :item :serie) ps)))
    (is (= [sq/transicao-s 120 sq/transicao-s 120 sq/transicao-s 0] (map :descanso-apos ps)))))

(deftest passos-series-diferentes-no-bloco
  (let [its [(item :empurrar-h) (item :puxar-h :alvo {:series 1 :alvo 5 :minimo 2})]
        ps  (sq/passos its [[0 1]])]
    (is (= [[0 0] [1 0] [0 1] [0 2]] (map (juxt :item :serie) ps)))
    (is (= 90 (:descanso-apos (nth ps 2))) "item sozinho na rodada: descanso cheio")))

(def sessao {:id "s" :itens [(item :empurrar-h) (item :puxar-h :unidade :seg :descanso nil)]})

(deftest registrar-inicia-descanso-por-timestamp
  (let [st (sq/iniciar sessao 1 1000)
        s1 (sq/registrar-serie st 8 5000)]
    (is (= 1 (:atual s1)))
    (is (= {[0 0] 8} (:reps s1)))
    (is (= 90 (sq/restante s1 5000)))
    (is (= 60 (sq/restante s1 35000)))
    (is (= 1 (sq/restante s1 94001)) "arredonda para cima")
    (is (not (sq/descanso-vencido? s1 94999)))
    (is (sq/descanso-vencido? s1 95000))
    (is (zero? (sq/restante s1 200000)))))

(deftest ajustar-e-pular-descanso
  (let [s1 (sq/registrar-serie (sq/iniciar sessao 1 0) 8 0)]
    (is (= 105 (sq/restante (sq/ajustar-descanso s1 15 0) 0)))
    (is (= 75 (sq/restante (sq/ajustar-descanso s1 -15 0) 0)))
    (is (zero? (sq/restante (sq/ajustar-descanso s1 -200 0) 0)) "nunca fica negativo")
    (is (zero? (sq/restante (sq/pular-descanso s1) 0)))))

(deftest valor-vazio-avanca-sem-gravar
  (let [s1 (sq/registrar-serie (sq/iniciar sessao 1 0) nil 0)]
    (is (= 1 (:atual s1)))
    (is (= {} (:reps s1)))
    (is (= {} (:reps (sq/registrar-serie s1 -3 0))) "valor negativo é ignorado")))

(deftest terminar-e-converter-para-feitas
  (let [st (reduce (fn [s v] (sq/registrar-serie s v 0)) (sq/iniciar sessao 1 0) [10 9 nil 5 6 7])
        res (sq/para-feitas st)]
    (is (sq/terminado? st))
    (is (nil? (sq/passo-atual st)))
    (is (zero? (sq/restante st 0)) "sem descanso depois do último passo")
    (is (= [[10 9] [5 6 7]] (map :feitas (:itens res))) "série em branco não entra em :feitas")
    (testing "registrar depois de terminar não muda nada"
      (is (= st (sq/registrar-serie st 99 0))))))

(deftest progresso-e-bloco-atual
  (let [st (sq/iniciar sessao 2 0)]
    (is (= {:feitos 0 :total 6 :bloco 1 :blocos 1} (sq/progresso st)))
    (is (= [0 1] (sq/bloco-atual st)))))

(deftest parcial-gera-feitas-vazio-para-itens-nao-feitos
  (let [st (sq/registrar-serie (sq/iniciar sessao 1 0) 10 0)
        res (sq/para-feitas st)]
    (is (= [[10] []] (map :feitas (:itens res))))))
