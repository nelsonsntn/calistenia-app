;; CONTRATO DO MÓDULO: geração determinística do treino do dia a partir de perfil, histórico e equipamentos
;; - gerar-treino(ctx) -> {:data :dia :itens [item] :aquecimento [str] :sem-opcao [padrao]}
;;   ctx = {:cadeias :regras :divisoes :perfil :sessoes :equipamentos :data}
;;   :equipamentos (set) é o do DIA; se ausente, usa (:equipamentos perfil).
;; - item prescrito = {:cadeia :degrau :nome :unidade :alvo {:series :alvo :minimo} :rebaixado? :descanso}
;;   (é o snapshot gravado na sessão; :rebaixado? = caiu de degrau por falta de equipamento).
;; Dia da divisão e cadeia (quando há várias por padrão) rotacionam pela contagem de sessões ativas.
;; Sem sorteio: mesmo histórico + mesma data + mesmo equipamento => mesmo treino.
(ns calistenia.domain.geracao
  (:require [calistenia.domain.progressao :as prog]))

(def aquecimento
  ["Mobilidade de punhos e ombros (2 min)"
   "Rotações de quadril e tornozelo (2 min)"
   "Prancha ou hollow body leve (2 x 20 s)"])

(def descanso {:reps 90 :seg 60})

(defn- dias-validos [divisoes dias]
  (if (contains? divisoes dias) dias 3))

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

(defn gerar-treino [{:keys [cadeias regras divisoes perfil sessoes equipamentos data]}]
  (let [equips   (or equipamentos (:equipamentos perfil) #{:chao})
        ativas   (remove :apagado? sessoes)
        rodada   (count ativas)
        dias     (dias-validos divisoes (get perfil :dias-semana 3))
        split    (get divisoes dias)
        dia      (mod rodada (count split))
        niveis   (prog/niveis cadeias regras perfil sessoes)
        por-padrao (fn [padrao]
                     (->> cadeias
                          (filter #(= padrao (:padrao (val %))))
                          (keep (fn [[cid c]] (prescricao cid c (get-in niveis [cid :idx]) equips)))
                          vec))
        resultado (for [padrao (nth split dia)
                        :let [cands (por-padrao padrao)]]
                    [padrao (when (seq cands) (escolher cands rodada))])]
    {:data       data
     :dia        dia
     :itens      (vec (keep second resultado))
     :aquecimento aquecimento
     :sem-opcao  (vec (keep (fn [[p item]] (when-not item p)) resultado))}))
