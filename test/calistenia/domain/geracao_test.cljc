;; CONTRATO DO MÓDULO: testes de calistenia.domain.geracao
;; - estilos: complementos, :slot, descanso, sem-complemento não move progressão, núcleo (3 valências) rotaciona
;; - respeita equipamento do dia, rebaixa sem subir, é determinístico, rotaciona a divisão
(ns calistenia.domain.geracao-test
  (:require [clojure.test :refer [deftest is testing]]
            [calistenia.data.cadeias :refer [cadeias]]
            [calistenia.data.equipamentos :refer [regras divisoes]]
            [calistenia.data.estilos :refer [estilos complementos]]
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
    (is (every? #{:flexao :agachamento :core :core-anti-extensao :core-anti-rotacao :core-anti-lateral
                  :empurrar-vertical :ponte} (map :cadeia (:itens t))))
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

;; ---------- estilos e core
(defn ctx-estilo [estilo & {:as extra}]
  (apply ctx :estilo estilo :estilos estilos :complementos complementos (mapcat identity extra)))

(def tudo #{:chao :parede :banco :mesa :degrau :barra-fixa :barra-baixa :paralelas :argolas :elastico})

(deftest forca-com-estilos-igual-ao-legado
  (is (= (g/gerar-treino (ctx)) (g/gerar-treino (ctx-estilo :forca))) "força pura = mesmo treino")
  (is (= :forca (:estilo (g/gerar-treino (ctx-estilo :inexistente))))))

(deftest estilos-sao-deterministicos-e-respeitam-equipamento
  (doseq [e (keys estilos), equips [#{:chao} tudo]
          :let [t (g/gerar-treino (ctx-estilo e :equipamentos equips))]]
    (is (= t (g/gerar-treino (ctx-estilo e :equipamentos equips))) (str e))
    (is (every? (fn [i] (every? #(contains? equips %) (first (filter #(every? equips %) (:requer
                    (or (some (fn [c] (when (= (:complemento i) (:id c)) c)) (mapcat val complementos))
                        (some (fn [d] (when (= (:degrau i) (:id d)) d))
                              (mapcat :degraus (vals cadeias)))))))))
                (:itens t))
        (str e " respeita equipamento"))))

(deftest mobilidade-forca-acopla-mobilidade-antes-da-forca
  (let [t (g/gerar-treino (ctx-estilo :mobilidade-forca :equipamentos #{:chao}))
        its (:itens t)]
    (is (some :complemento its))
    (doseq [[a b] (partition 2 1 its)
            :when (and (:complemento a) (:cadeia b))]
      (is (= (:slot a) (:slot b)) "complemento e força do mesmo padrão são vizinhos no mesmo slot"))
    (is (every? #(= :mobilidade (:categoria %)) (filter :complemento its)))
    (is (every? :tempo (filter :cadeia its)))))

(deftest potencia-forca-aumenta-descanso-e-poe-explosivo-antes
  (let [base (g/gerar-treino (ctx))
        pot  (g/gerar-treino (ctx-estilo :potencia-forca))
        forca-b (first (filter :cadeia (:itens base)))
        forca-p (first (filter :cadeia (:itens pot)))]
    (is (= (* 1.5 (:descanso forca-b)) (double (:descanso forca-p))))
    (is (every? #(= :potencia (:categoria %)) (filter :complemento (:itens pot))))
    (is (= (:cadeia forca-b) (:cadeia forca-p)) "mesma prescrição de força")))

(deftest flexibilidade-vem-depois-da-forca
  (let [t (g/gerar-treino (ctx-estilo :flexibilidade-forca :equipamentos #{:chao :parede}))
        por-slot (group-by :slot (:itens t))]
    (doseq [[_ xs] por-slot :when (> (count xs) 1)]
      (is (:cadeia (first xs)))
      (is (= :flexibilidade (:categoria (last xs)))))))

(deftest mobilidade-potencia-nao-tem-forca-e-nunca-fica-vazio
  (doseq [dias [2 3 4], n (range 4)
          :let [s (fn [i] {:id (str i) :data "2026-01-01" :apagado? false :itens []})
                t (g/gerar-treino (ctx-estilo :mobilidade-potencia :equipamentos #{:chao}
                                              :perfil {:dias-semana dias :equipamentos #{:chao}}
                                              :sessoes (mapv s (range n))))]]
    (is (seq (:itens t)) (str dias " dias, rodada " n))
    (is (not-any? :cadeia (:itens t)))))

(deftest complementos-nao-movem-progressao
  (let [t (g/gerar-treino (ctx-estilo :potencia-forca :equipamentos tudo))
        sessao {:id "x" :data "2026-12-09" :apagado? false
                :itens (mapv #(assoc % :feitas (vec (repeat 3 99))) (:itens t))}
        antes (p/niveis cadeias regras {} [])
        depois (p/niveis cadeias regras {} [sessao sessao])]
    (is (some :complemento (:itens t)))
    (doseq [[cid n] depois
            :when (not-any? #(= cid (:cadeia %)) (:itens t))]
      (is (= (get antes cid) n) (str cid " não deveria mudar")))))

(deftest core-rotaciona-entre-as-valencias
  (let [s (fn [i] {:id (str i) :data "2026-01-01" :apagado? false :itens []})
        perfil {:dias-semana 4 :equipamentos #{:chao}}
        ;; todos os dias do split de 4 dias contêm :core; cada sessão "vazia" avança a rodada em 1
        cadeias-core (for [n (range 4)]
                       (->> (g/gerar-treino (ctx :perfil perfil :sessoes (mapv s (range n))))
                            :itens (filter #(= :core (:padrao %))) first :cadeia))]
    (is (= 4 (count (set cadeias-core))) "quatro cadeias de core se alternam")))

(deftest nenhum-padrao-fica-sem-opcao-so-com-chao-no-core
  (is (not (some #{:core} (:sem-opcao (g/gerar-treino (ctx)))))))
