;; CONTRATO DO MÓDULO: cadeias de core das três valências de estabilização (dados puros, mesmo formato de cadeias.cljc)
;; - cadeias-core : :core-anti-extensao (resistir a arquear a lombar), :core-anti-rotacao (resistir a girar),
;;                  :core-anti-lateral (resistir a inclinar de lado); todas com :padrao :core e :valencia.
;; A cadeia :core original (flexão de quadril/tronco) continua em cadeias.cljc, intacta.
;; Degraus do mais fácil ao mais difícil; ids estáveis (o histórico os referencia — nunca renomear/reordenar).
;; Unilaterais: a meta é por lado. :fontes vazio quando o degrau é prática comum sem origem única.
(ns calistenia.data.cadeias-core)

(def cadeias-core
  {:core-anti-extensao
   {:nome "Core · anti-extensão" :padrao :core :valencia :anti-extensao
    :degraus
    [{:id :antiext/prancha-joelhos :nome "Prancha com joelhos apoiados" :unidade :seg :requer [#{:chao}] :series 3 :alvo 30 :minimo 10 :fontes [:RR]}
     {:id :antiext/prancha :nome "Prancha (antebraços)" :unidade :seg :requer [#{:chao}] :series 3 :alvo 40 :minimo 15 :fontes [:RR :OG]}
     {:id :antiext/prancha-longa :nome "Prancha longa (braços à frente)" :unidade :seg :requer [#{:chao}] :series 3 :alvo 30 :minimo 10 :fontes [:OG]}
     {:id :antiext/body-saw :nome "Prancha com balanço (body saw)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes []}
     {:id :antiext/pes-elevados :nome "Prancha com pés elevados" :unidade :seg :requer [#{:banco} #{:degrau} #{:mesa}] :series 3 :alvo 30 :minimo 10 :fontes []}
     {:id :antiext/rollout-argolas :nome "Rollout nas argolas (de joelhos)" :unidade :reps :requer [#{:argolas}] :series 3 :alvo 8 :minimo 4 :fontes [:OG]}]}

   :core-anti-rotacao
   {:nome "Core · anti-rotação" :padrao :core :valencia :anti-rotacao
    :degraus
    [{:id :antirot/bird-dog :nome "Bird-dog (por lado)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes [:RR]}
     {:id :antirot/prancha-toque :nome "Prancha com toque no ombro (por lado)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes []}
     {:id :antirot/prancha-braco :nome "Prancha com braço estendido (por lado)" :unidade :seg :requer [#{:chao}] :series 3 :alvo 20 :minimo 8 :fontes [:OG]}
     {:id :antirot/prancha-braco-perna :nome "Prancha com braço e perna opostos (por lado)" :unidade :seg :requer [#{:chao}] :series 3 :alvo 15 :minimo 5 :fontes []}
     {:id :antirot/pallof :nome "Pallof press com elástico (por lado)" :unidade :reps :requer [#{:elastico}] :series 3 :alvo 10 :minimo 5 :fontes []}]}

   :core-anti-lateral
   {:nome "Core · anti-flexão lateral" :padrao :core :valencia :anti-lateral
    :degraus
    [{:id :antilat/lateral-joelho :nome "Prancha lateral com joelho apoiado (por lado)" :unidade :seg :requer [#{:chao}] :series 3 :alvo 20 :minimo 8 :fontes [:RR]}
     {:id :antilat/lateral :nome "Prancha lateral (por lado)" :unidade :seg :requer [#{:chao}] :series 3 :alvo 30 :minimo 10 :fontes [:RR :OG]}
     {:id :antilat/lateral-elevacao :nome "Prancha lateral com elevação de perna (por lado)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes []}
     {:id :antilat/lateral-pes-elevados :nome "Prancha lateral com pés elevados (por lado)" :unidade :seg :requer [#{:banco} #{:degrau} #{:mesa}] :series 3 :alvo 30 :minimo 10 :fontes []}
     {:id :antilat/copenhagen :nome "Copenhagen (perna superior no banco, por lado)" :unidade :seg :requer [#{:banco} #{:mesa}] :series 3 :alvo 20 :minimo 8 :fontes []}]}})
