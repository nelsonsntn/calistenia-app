;; CONTRATO DO MÓDULO: presets embutidos de equipamento (dados puros)
;; - presets-embutidos : mapa id-kw -> {:nome str :equipamentos #{id-equipamento}}
;; Presets do usuário ficam em (:presets perfil) com o mesmo formato (ids string "p-...").
;; Todos os equipamentos devem existir em calistenia.data.equipamentos/equipamentos.
(ns calistenia.data.presets)

(def presets-embutidos
  {:so-chao       {:nome "Só chão"            :equipamentos #{:chao}}
   :quarto        {:nome "Quarto + parede"    :equipamentos #{:chao :parede :banco :mesa}}
   :casa-barra    {:nome "Casa com barra fixa" :equipamentos #{:chao :parede :banco :barra-fixa}}
   :parque        {:nome "Parque / barras"    :equipamentos #{:chao :barra-fixa :barra-baixa :paralelas :banco :degrau}}
   :argolas       {:nome "Argolas + chão"     :equipamentos #{:chao :parede :argolas :banco}}
   :viagem        {:nome "Viagem (elástico)"  :equipamentos #{:chao :parede :elastico}}})
