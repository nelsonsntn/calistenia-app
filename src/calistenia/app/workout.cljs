;; CONTRATO DO MÓDULO: tela do modo Workout (um exercício por vez, descanso com contagem, caixa de reps)
;; - tela -> hiccup : renderiza o estado `(:workout @app)` de calistenia.domain.sequencia; sem regra de negócio aqui
;;   · cartão do exercício (nome, meta, ritmo, desenho + descrição), bloco solo/bi-set/tri-set com progresso por item
;;   · descanso: contagem regressiva por timestamp, −15 s / +15 s / pular; ao vencer, vibra (ver estado/tique!)
;;   · caixa de reps (ou segundos, com cronômetro para isométricos), pré-preenchida com a meta
;;   · concluído: resumo + salvar; também "Encerrar e salvar" parcial, "Descartar" e "Voltar às abas" (mantém o progresso)
;; - salvar-workout! : grava a sessão congelada (mesmo :id) com :feitas via reg/registrar, limpa o workout e sincroniza
(ns calistenia.app.workout
  (:require [reagent.core :as r]
            [clojure.string :as str]
            [calistenia.domain.registro :as reg]
            [calistenia.domain.sequencia :as sq]
            [calistenia.app.desenho :as des]
            [calistenia.app.estado :refer [app relogio agora mudar-estado! sincronizar-agora!]]))

(defn- numero [v]
  (let [n (js/parseInt v 10)] (when-not (js/isNaN n) n)))

(defn- mmss [s] (str (quot s 60) ":" (when (< (mod s 60) 10) "0") (mod s 60)))

(defn- item-do-passo [st p] (nth (get-in st [:sessao :itens]) (:item p)))

(defn salvar-workout! [st]
  (let [sessao (assoc (sq/para-feitas st) :atualizado-em (agora))]
    (mudar-estado! reg/registrar sessao)
    (swap! app assoc :workout nil :workout-visivel? false :rascunho {})
    (sincronizar-agora!)))

(defn- descartar! []
  (when (js/confirm "Descartar este workout? Nada será salvo.")
    (swap! app assoc :workout nil :workout-visivel? false)))

(defn- rotulo-grupo [n]
  (case n 1 "Solo" 2 "Bi-set" 3 "Tri-set" (str n "-set")))

(defn- feitas-do-item [st i]
  (count (filter #(= i (:item %)) (take (:atual st) (:passos st)))))

(defn- lista-bloco [st]
  (let [p (sq/passo-atual st)
        itens (get-in st [:sessao :itens])]
    [:ol.bloco
     (for [i (sq/bloco-atual st)
           :let [it (nth itens i)]]
       ^{:key i}
       [:li {:class (when (= i (:item p)) "atual")}
        (:nome it) " — " (feitas-do-item st i) "/" (get-in it [:alvo :series])])]))

(defn- cronometro [valor inicio]
  (if @inicio
    [:p.cronometro
     (quot (- @relogio @inicio) 1000) " s "
     [:button.chip {:on-click #(do (reset! valor (str (quot (- (agora) @inicio) 1000)))
                                   (reset! inicio nil))}
      "Parar e usar"]]
    [:button.chip {:on-click #(reset! inicio (agora))} "Iniciar contagem"]))

(defn- caixa-reps [item]
  (let [valor (r/atom (str (get-in item [:alvo :alvo])))
        inicio (r/atom nil)]
    (fn [item]
      (let [seg? (= :seg (:unidade item))]
        [:div.entrada
         [:label.linha (if seg? "Segundos feitos" "Repetições feitas")
          [:input.serie.grande {:type "number" :inputMode "numeric" :min 0 :value @valor
                                :on-change #(reset! valor (.. % -target -value))}]]
         (when seg? [cronometro valor inicio])
         [:button.primario {:on-click #(swap! app update :workout sq/registrar-serie (numero @valor) (agora))}
          "Registrar série"]]))))

(defn- painel-descanso [st restante]
  (let [p (sq/passo-atual st)
        item (item-do-passo st p)]
    [:section.cartao.descanso {:role "timer"}
     [:h3 "Descanso"]
     [:p.relogio (mmss restante)]
     [:p.meta "Próximo: " (:nome item) " · série " (inc (:serie p)) "/" (get-in item [:alvo :series])]
     [:div.acoes
      [:button.chip {:on-click #(swap! app update :workout sq/ajustar-descanso -15 (agora))} "−15 s"]
      [:button.chip {:on-click #(swap! app update :workout sq/ajustar-descanso 15 (agora))} "+15 s"]
      [:button.primario {:on-click #(swap! app update :workout sq/pular-descanso)} "Pular descanso"]]]))

(defn- rotulo-meta [{:keys [unidade alvo]}]
  (str (:series alvo) " × " (:alvo alvo) (if (= unidade :seg) " s" " reps") " (mín. " (:minimo alvo) ")"))

(defn- cartao-exercicio [st p item]
  [:section.cartao
   [:p.meta (rotulo-grupo (:em-bloco p)) " · série " (inc (:serie p)) "/" (get-in item [:alvo :series])]
   [:h2 (:nome item)]
   [:p.meta (rotulo-meta item)
    (when (:complemento item) [:span.etiqueta (name (:categoria item))])]
   [des/cartao-descricao item]])

(defn- resumo [st]
  [:section.cartao
   [:h2 "Treino concluído"]
   [:ul (for [[i it] (map-indexed vector (get-in (sq/para-feitas st) [:itens]))]
          ^{:key i} [:li (:nome it) ": " (if (seq (:feitas it)) (str/join " / " (:feitas it)) "—")])]
   [:button.primario {:on-click #(salvar-workout! st)} "Salvar treino"]])

(defn tela []
  (let [st (:workout @app)
        agora* @relogio
        p (sq/passo-atual st)
        {:keys [feitos total bloco blocos]} (sq/progresso st)
        restante (sq/restante st agora*)]
    [:main.workout
     [:div.topo
      [:button.chip {:on-click #(swap! app assoc :workout-visivel? false)} "← Voltar às abas"]
      [:p.meta (if p (str "Bloco " bloco "/" blocos " · ") "") feitos "/" total " séries"]]
     [:progress {:max total :value feitos :aria-label "Progresso do workout"}]
     (if (sq/terminado? st)
       [resumo st]
       (let [item (item-do-passo st p)]
         [:div
          [lista-bloco st]
          [cartao-exercicio st p item]
          (if (pos? restante)
            [painel-descanso st restante]
            ^{:key (:atual st)} [caixa-reps item])]))
     [:div.rodape
      [:button.chip {:disabled (empty? (:reps st)) :on-click #(salvar-workout! st)} "Encerrar e salvar"]
      [:button.perigo {:on-click descartar!} "Descartar"]]]))
