;; CONTRATO DO MÓDULO: estado de treino imutável (perfil + sessões) e mesclagem entre dispositivos
;; Estado: {:perfil {:dias-semana :equipamentos #{} :nivel-inicial {cadeia idx} :atualizado-em ms
;;                   :estilo kw :agrupamento 1|2|3 :presets {id {:nome :equipamentos}}}
;;          :sessoes [{:id :data :atualizado-em ms :apagado? :itens [item+:feitas] :notas}]}
;; - estado-vazio                           -> estado inicial
;; - completar-perfil(estado)               -> estado : preenche chaves novas ausentes (perfis salvos antes delas)
;; - nova-sessao(treino id agora)           -> sessão a partir do treino gerado (itens com :feitas [])
;; - registrar(estado sessao)               -> novo estado (upsert por :id)
;; - apagar(estado id agora)                -> novo estado com tombstone (:apagado? true)
;; - atualizar-perfil(estado mudancas agora)-> novo estado
;; - ativas(estado)                         -> sessões não apagadas por :data
;; - recordes(estado)                       -> {degrau-id melhor-marca}
;; - mesclar(a b)                           -> estado : união por :id, vence maior :atualizado-em (LWW)
;; Tudo puro: ids e relógio entram como argumento.
(ns calistenia.domain.registro)

(def perfil-padrao
  {:dias-semana 3 :equipamentos #{:chao :parede :banco :mesa} :nivel-inicial {} :atualizado-em 0
   :estilo :forca :agrupamento 1 :presets {}})

(def estado-vazio
  {:perfil  perfil-padrao
   :sessoes []})

(defn completar-perfil [estado]
  (update estado :perfil #(merge perfil-padrao %)))

(defn nova-sessao [treino id agora]
  {:id            id
   :data          (:data treino)
   :atualizado-em agora
   :apagado?      false
   :itens         (mapv #(assoc (select-keys % [:cadeia :degrau :complemento :categoria :padrao :slot
                                                   :nome :unidade :alvo :descanso :tempo :rebaixado?]) :feitas [])
                        (:itens treino))
   :notas         ""})

(defn- upsert [sessoes sessao]
  (if (some #(= (:id %) (:id sessao)) sessoes)
    (mapv #(if (= (:id %) (:id sessao)) sessao %) sessoes)
    (conj (vec sessoes) sessao)))

(defn registrar [estado sessao]
  (update estado :sessoes upsert sessao))

(defn apagar [estado id agora]
  (update estado :sessoes
          (fn [ss] (mapv #(if (= (:id %) id) (assoc % :apagado? true :atualizado-em agora) %) ss))))

(defn atualizar-perfil [estado mudancas agora]
  (update estado :perfil merge mudancas {:atualizado-em agora}))

(defn ativas [estado]
  (->> (:sessoes estado) (remove :apagado?) (sort-by (juxt :data :id)) vec))

(defn recordes [estado]
  (reduce (fn [acc {:keys [degrau feitas]}]
            (if (seq feitas)
              (update acc degrau (fnil max 0) (reduce max feitas))
              acc))
          {}
          (mapcat :itens (ativas estado))))

(defn- mais-novo [a b]
  (if (>= (:atualizado-em a 0) (:atualizado-em b 0)) a b))

(defn mesclar [a b]
  (let [por-id (fn [ss] (into {} (map (juxt :id identity)) ss))
        uniao  (merge-with mais-novo (por-id (:sessoes a)) (por-id (:sessoes b)))]
    {:perfil  (mais-novo (:perfil a) (:perfil b))
     :sessoes (->> (vals uniao) (sort-by (juxt :data :id)) vec)}))
