;; CONTRATO DO MÓDULO: componentes Reagent do desenho (boneco de palito animado em 2 quadros) e da descrição
;; - figura(quadros)          -> hiccup <svg> : alterna início/fim por CSS (classes .q1/.q2); só atributos de
;;                               apresentação e classes (CSP: sem <style> nem style inline); respeita prefers-reduced-motion
;; - cartao-descricao(item)   -> hiccup : figura + texto + dicas do exercício (via domain.descricao com fallback)
(ns calistenia.app.desenho
  (:require [calistenia.core.desenho :as d]
            [calistenia.domain.descricao :as dsc]))

(def ^:private n-ossos (count d/ossos))

(defn- quadro [classe q]
  (let [{:keys [linhas cabeca]} (d/segmentos q)
        [cx cy rr] cabeca]
    (into [:g {:class classe}
           [:circle {:cx cx :cy cy :r rr}]]
          (map-indexed (fn [i [x1 y1 x2 y2]]
                         [:line {:key i :class (if (< i n-ossos) "osso" "apoio")
                                 :x1 x1 :y1 y1 :x2 x2 :y2 y2}])
                       linhas))))

(defn figura [quadros]
  (let [[a b] quadros]
    [:svg.figura {:viewBox "0 0 100 60" :role "img" :aria-label "Desenho do exercício, posição inicial e final"}
     [quadro "q1" a]
     [quadro "q2" (or b a)]]))

(defn cartao-descricao [item]
  (let [{:keys [texto dicas quadros]} (dsc/descricao-de item)]
    [:div.descricao
     [figura quadros]
     [:p texto]
     (when (seq dicas)
       [:ul.dicas (for [[i t] (map-indexed vector dicas)] ^{:key i} [:li t])])
     (when (:tempo item) [:p.meta "Ritmo: " (:tempo item)])]))
