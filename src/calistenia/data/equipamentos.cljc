;; CONTRATO DO MÓDULO: catálogo estático de equipamentos e regras de progressão (dados puros)
;; - equipamentos : mapa id-keyword -> nome legível (pt-BR)
;; - padroes      : mapa padrão de movimento -> nome legível
;; - regras       : mapa de regras de progressão {:sessoes-para-avancar :falhas-para-recuar}
;; - divisoes     : dias/semana -> vetor de dias, cada dia = vetor de padrões treinados
(ns calistenia.data.equipamentos)

(def equipamentos
  {:chao        "Chão (sem equipamento)"
   :parede      "Parede"
   :banco       "Banco / cadeira firme"
   :degrau      "Degrau / caixa"
   :mesa        "Mesa firme"
   :barra-baixa "Barra baixa (australiana)"
   :barra-fixa  "Barra fixa"
   :paralelas   "Paralelas / barras paralelas"
   :argolas     "Argolas"
   :elastico    "Elástico de resistência"})

(def padroes
  {:empurrar-h "Empurrar horizontal"
   :empurrar-v "Empurrar vertical"
   :puxar-h    "Puxar horizontal"
   :puxar-v    "Puxar vertical"
   :pernas     "Pernas (agachamento)"
   :dobradica  "Cadeia posterior / ponte"
   :core       "Core"})

(def regras
  {:sessoes-para-avancar 2
   :falhas-para-recuar   2})

(def divisoes
  {2 [[:empurrar-h :empurrar-v :puxar-h :puxar-v :pernas :dobradica :core]
      [:empurrar-h :empurrar-v :puxar-h :puxar-v :pernas :dobradica :core]]
   3 [[:empurrar-h :empurrar-v :puxar-h :puxar-v :pernas :core]
      [:empurrar-h :puxar-h :puxar-v :dobradica :core]
      [:empurrar-h :empurrar-v :puxar-h :pernas :dobradica :core]]
   4 [[:empurrar-h :empurrar-v :core]
      [:puxar-h :puxar-v :core]
      [:pernas :dobradica :core]
      [:empurrar-h :puxar-h :pernas :core]]})
