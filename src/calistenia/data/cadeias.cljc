;; CONTRATO DO MÓDULO: cadeias de progressão de calistenia (dados puros, sem comportamento)
;; - cadeias : mapa cadeia-id -> {:nome :padrao :degraus [degrau ...]}, degraus do mais fácil ao mais difícil
;;   = cadeias-base (força) + cadeias-core (3 valências de estabilização, em cadeias_core.cljc)
;; Degrau: {:id :nome :unidade (:reps|:seg) :requer [#{equip}...] :series :alvo :minimo :fontes [..]}
;;   :requer = alternativas (OR); degrau executável se ALGUM conjunto ⊆ equipamentos do dia.
;;   :alvo   = reps (ou segundos) por série para contar como "meta batida"; :minimo = abaixo disso = falha.
;; Metas conservadoras e próprias; :fontes cita só a origem do degrau/padrão (sem reproduzir texto):
;;   CC = Convict Conditioning (Wade); OG = Overcoming Gravity (Low); YAYOG = You Are Your Own Gym (Lauren);
;;   NG = Never Gymless (Enamait); BGB = Building the Gymnastic Body (Sommer); RR = Recommended Routine (r/bwf).
(ns calistenia.data.cadeias
  (:require [calistenia.data.cadeias-core :refer [cadeias-core]]))

(def cadeias-base
  {:flexao
   {:nome "Flexões" :padrao :empurrar-h
    :degraus
    [{:id :flexao/parede :nome "Flexão na parede" :unidade :reps :requer [#{:parede}] :series 3 :alvo 15 :minimo 8 :fontes [:CC]}
     {:id :flexao/inclinada :nome "Flexão inclinada (mãos elevadas)" :unidade :reps :requer [#{:banco} #{:degrau} #{:mesa} #{:barra-baixa} #{:paralelas}] :series 3 :alvo 12 :minimo 6 :fontes [:CC :RR]}
     {:id :flexao/joelhos :nome "Flexão com joelhos no chão" :unidade :reps :requer [#{:chao}] :series 3 :alvo 12 :minimo 6 :fontes [:CC]}
     {:id :flexao/completa :nome "Flexão completa" :unidade :reps :requer [#{:chao}] :series 3 :alvo 12 :minimo 6 :fontes [:CC :YAYOG :NG]}
     {:id :flexao/fechada :nome "Flexão fechada" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes [:CC]}
     {:id :flexao/diamante :nome "Flexão diamante" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes [:YAYOG :NG]}
     {:id :flexao/arqueiro :nome "Flexão arqueiro (por lado)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 8 :minimo 4 :fontes [:CC :OG]}
     {:id :flexao/uma-mao-apoiada :nome "Flexão de uma mão com apoio" :unidade :reps :requer [#{:chao}] :series 3 :alvo 6 :minimo 3 :fontes [:CC]}
     {:id :flexao/uma-mao :nome "Flexão de uma mão (por lado)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 5 :minimo 2 :fontes [:CC]}]}

   :empurrar-vertical
   {:nome "Empurrar vertical" :padrao :empurrar-v
    :degraus
    [{:id :vertical/pike :nome "Flexão pike" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes [:RR :OG]}
     {:id :vertical/pike-elevada :nome "Flexão pike com pés elevados" :unidade :reps :requer [#{:banco} #{:degrau} #{:mesa}] :series 3 :alvo 10 :minimo 5 :fontes [:OG]}
     {:id :vertical/parada-cabeca-parede :nome "Parada de cabeça na parede" :unidade :seg :requer [#{:parede}] :series 3 :alvo 30 :minimo 10 :fontes [:CC]}
     {:id :vertical/parada-mao-parede :nome "Parada de mão na parede" :unidade :seg :requer [#{:parede}] :series 3 :alvo 30 :minimo 10 :fontes [:CC :BGB]}
     {:id :vertical/flexao-parada-mao :nome "Flexão de parada de mão na parede" :unidade :reps :requer [#{:parede}] :series 3 :alvo 5 :minimo 2 :fontes [:CC :OG]}]}

   :puxada-horizontal
   {:nome "Remada horizontal" :padrao :puxar-h
    :degraus
    [{:id :remada/alta :nome "Remada australiana alta (corpo mais em pé)" :unidade :reps :requer [#{:barra-baixa} #{:argolas} #{:mesa}] :series 3 :alvo 12 :minimo 6 :fontes [:RR :YAYOG]}
     {:id :remada/padrao :nome "Remada australiana (corpo horizontal)" :unidade :reps :requer [#{:barra-baixa} #{:argolas} #{:mesa}] :series 3 :alvo 10 :minimo 5 :fontes [:RR :OG]}
     {:id :remada/pes-elevados :nome "Remada australiana com pés elevados" :unidade :reps :requer [#{:barra-baixa :banco} #{:argolas :banco} #{:barra-baixa :degrau} #{:argolas :degrau}] :series 3 :alvo 8 :minimo 4 :fontes [:OG]}
     {:id :remada/uma-mao :nome "Remada australiana unilateral (por lado)" :unidade :reps :requer [#{:barra-baixa} #{:argolas}] :series 3 :alvo 6 :minimo 3 :fontes [:CC :OG]}]}

   :barra-fixa
   {:nome "Barra fixa" :padrao :puxar-v
    :degraus
    [{:id :barra/pendurar :nome "Pendurar na barra (escápulas ativas)" :unidade :seg :requer [#{:barra-fixa} #{:argolas}] :series 3 :alvo 20 :minimo 8 :fontes [:RR :OG]}
     {:id :barra/negativa :nome "Barra fixa negativa" :unidade :reps :requer [#{:barra-fixa} #{:argolas}] :series 3 :alvo 5 :minimo 2 :fontes [:RR]}
     {:id :barra/elastico :nome "Barra fixa com elástico" :unidade :reps :requer [#{:barra-fixa :elastico}] :series 3 :alvo 8 :minimo 4 :fontes [:RR]}
     {:id :barra/completa :nome "Barra fixa (pegada pronada)" :unidade :reps :requer [#{:barra-fixa}] :series 3 :alvo 8 :minimo 4 :fontes [:CC :YAYOG :NG]}
     {:id :barra/fechada :nome "Barra fixa pegada supinada" :unidade :reps :requer [#{:barra-fixa}] :series 3 :alvo 10 :minimo 5 :fontes [:YAYOG]}
     {:id :barra/arqueiro :nome "Barra fixa arqueiro (por lado)" :unidade :reps :requer [#{:barra-fixa}] :series 3 :alvo 5 :minimo 2 :fontes [:CC :OG]}]}

   :agachamento
   {:nome "Agachamento" :padrao :pernas
    :degraus
    [{:id :agacha/parcial :nome "Agachamento parcial" :unidade :reps :requer [#{:chao}] :series 3 :alvo 15 :minimo 8 :fontes [:CC]}
     {:id :agacha/livre :nome "Agachamento livre" :unidade :reps :requer [#{:chao}] :series 3 :alvo 20 :minimo 10 :fontes [:CC :YAYOG :NG]}
     {:id :agacha/bulgaro :nome "Agachamento búlgaro (por perna)" :unidade :reps :requer [#{:banco} #{:degrau} #{:mesa}] :series 3 :alvo 10 :minimo 5 :fontes [:YAYOG :NG]}
     {:id :agacha/pistol-assistido :nome "Pistol assistido (por perna)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 8 :minimo 4 :fontes [:CC :OG]}
     {:id :agacha/pistol :nome "Pistol / agachamento unilateral (por perna)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 5 :minimo 2 :fontes [:CC :OG]}]}

   :ponte
   {:nome "Ponte glútea / cadeia posterior" :padrao :dobradica
    :degraus
    [{:id :ponte/curta :nome "Ponte glútea" :unidade :reps :requer [#{:chao}] :series 3 :alvo 15 :minimo 8 :fontes [:CC :NG]}
     {:id :ponte/uma-perna :nome "Ponte glútea unilateral (por perna)" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes [:CC]}
     {:id :ponte/pes-elevados :nome "Ponte glútea com pés elevados" :unidade :reps :requer [#{:banco} #{:degrau} #{:mesa}] :series 3 :alvo 12 :minimo 6 :fontes [:CC :OG]}
     {:id :ponte/uma-perna-elevada :nome "Ponte unilateral com pé elevado (por perna)" :unidade :reps :requer [#{:banco} #{:degrau} #{:mesa}] :series 3 :alvo 8 :minimo 4 :fontes [:CC]}]}

   :core
   {:nome "Core" :padrao :core
    :degraus
    [{:id :core/joelhos-deitado :nome "Elevação de joelhos deitado" :unidade :reps :requer [#{:chao}] :series 3 :alvo 12 :minimo 6 :fontes [:CC]}
     {:id :core/pernas-deitado :nome "Elevação de pernas deitado" :unidade :reps :requer [#{:chao}] :series 3 :alvo 10 :minimo 5 :fontes [:CC :YAYOG]}
     {:id :core/hollow-body :nome "Hollow body (isométrico)" :unidade :seg :requer [#{:chao}] :series 3 :alvo 30 :minimo 10 :fontes [:OG :BGB :RR]}
     {:id :core/joelhos-pendurado :nome "Elevação de joelhos pendurado" :unidade :reps :requer [#{:barra-fixa} #{:argolas} #{:paralelas}] :series 3 :alvo 10 :minimo 5 :fontes [:CC]}
     {:id :core/pernas-pendurado :nome "Elevação de pernas pendurado" :unidade :reps :requer [#{:barra-fixa} #{:argolas}] :series 3 :alvo 8 :minimo 4 :fontes [:CC :NG]}
     {:id :core/l-sit :nome "L-sit nas paralelas (isométrico)" :unidade :seg :requer [#{:paralelas} #{:argolas}] :series 3 :alvo 15 :minimo 5 :fontes [:OG :BGB]}]}})

(def cadeias (merge cadeias-base cadeias-core))
