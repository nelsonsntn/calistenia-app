;; CONTRATO DO MÓDULO: geração determinística do treino do dia a partir de perfil, histórico, equipamentos e estilo
;; - gerar-treino(ctx) -> {:data :dia :estilo :itens [item] :aquecimento [str] :sem-opcao [padrao]}
;;   ctx = {:cadeias :regras :divisoes :perfil :sessoes :equipamentos :data  :estilo :estilos :complementos}
;;   :equipamentos (set) é o do DIA; se ausente, usa (:equipamentos perfil).
;;   :estilo (kw) escolhe em :estilos; ausente ou desconhecido = força pura (comportamento original).
;; - item de força  = {:cadeia :degrau :nome :unidade :alvo {:series :alvo :minimo} :rebaixado? :descanso
;;                     :padrao :slot :tempo}   (snapshot gravado na sessão; :rebaixado? = caiu de degrau)
;; - item de complemento = {:complemento :categoria :nome :unidade :alvo :padrao :slot :estilo :descanso}
;;   (sem :cadeia: nunca move a progressão). Itens do mesmo :slot (padrão) são vizinhos e formam um bi-set natural.
;; Dia da divisão e cadeia/complemento (quando há vários) rotacionam pela contagem de sessões ativas.
;; Cadeias candidatas são ordenadas por id: a rotação não depende da ordem interna do mapa.
;; Sem sorteio: mesmo histórico + mesma data + mesmo equipamento + mesmo estilo => mesmo treino.
(ns calistenia.domain.geracao
  (:require [calistenia.domain.progressao :as prog]))

(def aquecimento
  ["Mobilidade de punhos e ombros (2 min)"
   "Rotações de quadril e tornozelo (2 min)"
   "Prancha ou hollow body leve (2 x 20 s)"])

(def descanso {:reps 90 :seg 60})

(defn- dias-validos [divisoes dias]
  (if (contains? divisoes dias) dias 3))

(defn- arredondar [x] (long (+ x 0.5)))

(defn- prescricao [cadeia-id cadeia idx-atual equips]
  (let [degraus (:degraus cadeia)
        idx     (prog/degrau-executavel degraus idx-atual equips)]
    (when idx
      (let [d (nth degraus idx)]
        {:cadeia      cadeia-id
         :degrau      (:id d)
         :nome        (:nome d)
         :unidade     (:unidade d)
         :alvo        (select-keys d [:series :alvo :minimo])
         :rebaixado?  (< idx (min idx-atual (dec (count degraus))))
         :descanso    (get descanso (:unidade d))}))))

(defn- escolher [candidatos rodada]
  (nth candidatos (mod rodada (count candidatos))))

(defn- item-forca [item padrao est mult]
  (cond-> (assoc item :padrao padrao :slot padrao
                 :descanso (arredondar (* (:descanso item) mult)))
    (:tempo est) (assoc :tempo (:tempo est))))

(defn- item-complemento [c padrao estilo mult]
  {:complemento (:id c) :categoria (:categoria c) :nome (:nome c) :unidade (:unidade c)
   :alvo (:alvo c) :padrao padrao :slot padrao :estilo estilo
   :descanso (arredondar (* (:descanso c) mult))})

(defn- complementos-do-padrao [complementos padrao categorias equips rodada estilo mult]
  (vec (keep (fn [cat]
               (let [cands (->> (get complementos padrao)
                                (filter #(and (= cat (:categoria %)) (prog/executavel? % equips)))
                                vec)]
                 (when (seq cands)
                   (item-complemento (escolher cands rodada) padrao estilo mult))))
             categorias)))

(defn gerar-treino [{:keys [cadeias regras divisoes perfil sessoes equipamentos data estilo estilos complementos]}]
  (let [equips     (or equipamentos (:equipamentos perfil) #{:chao})
        est        (get estilos estilo)
        forca?     (get est :forca? true)
        mult       (get est :descanso-mult 1.0)
        ativas     (remove :apagado? sessoes)
        rodada     (count ativas)
        dias       (dias-validos divisoes (get perfil :dias-semana 3))
        split      (get divisoes dias)
        dia        (mod rodada (count split))
        niveis     (prog/niveis cadeias regras perfil sessoes)
        por-padrao (fn [padrao]
                     (->> cadeias
                          (filter #(= padrao (:padrao (val %))))
                          (sort-by key)
                          (keep (fn [[cid c]] (prescricao cid c (get-in niveis [cid :idx]) equips)))
                          vec))
        monta      (fn [padrao]
                     (let [cands  (por-padrao padrao)
                           forca  (when (and forca? (seq cands))
                                    (item-forca (escolher cands rodada) padrao est mult))
                           comp   (fn [cats] (complementos-do-padrao complementos padrao cats equips rodada estilo mult))
                           itens  (if (and forca? (nil? forca))
                                    []
                                    (vec (concat (comp (:antes est)) (when forca [forca]) (comp (:depois est)))))]
                       {:padrao padrao :itens itens}))
        resultado  (mapv monta (nth split dia))]
    {:data        data
     :dia         dia
     :estilo      (if est estilo :forca)
     :itens       (vec (mapcat :itens resultado))
     :aquecimento (or (:aquecimento est) aquecimento)
     :sem-opcao   (vec (keep (fn [{:keys [padrao itens]}] (when (empty? itens) padrao)) resultado))}))
