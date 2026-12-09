;; CONTRATO DO MÓDULO: geometria pura de bonecos de palito (sem DOM) para desenhar exercícios
;; Quadro = {:p [[x y] ×11 na ordem de `juntas`] :extras [[x1 y1 x2 y2] ...]} em viewBox 100×60.
;; - juntas                 : ordem dos 11 pontos (cabeça, pescoço/ombro, cotovelos, mãos, quadril, joelhos, pés)
;; - ossos                  : pares de juntas ligados por segmento
;; - quadro-valido?(quadro) -> bool : 11 pontos numéricos dentro de 0..100 × 0..60
;; - segmentos(quadro)      -> {:linhas [[x1 y1 x2 y2]...] :cabeca [cx cy r]} : pronto para <line>/<circle>
(ns calistenia.core.desenho)

(def juntas [:cab :pesc :cotA :maoA :cotB :maoB :quad :joeA :peA :joeB :peB])

(def ossos
  [[:pesc :quad] [:pesc :cotA] [:cotA :maoA] [:pesc :cotB] [:cotB :maoB]
   [:quad :joeA] [:joeA :peA] [:quad :joeB] [:joeB :peB]])

(def raio-cabeca 4)

(defn- ponto-valido? [p]
  (and (vector? p) (= 2 (count p)) (every? number? p)
       (<= 0 (first p) 100) (<= 0 (second p) 60)))

(defn quadro-valido? [{:keys [p]}]
  (boolean (and (vector? p) (= (count juntas) (count p)) (every? ponto-valido? p))))

(defn segmentos [{:keys [p extras]}]
  (let [pts (zipmap juntas p)
        [cx cy] (:cab pts)]
    {:linhas (into (vec (for [[a b] ossos] (into (get pts a) (get pts b))))
                   (or extras []))
     :cabeca [cx cy raio-cabeca]}))
