;; CONTRATO DO MÓDULO: componentes Reagent dos presets de equipamento (apresentação; regras em domain.presets)
;; - chips-presets(perfil ativos aplicar!) -> hiccup : um chip por preset; ativo se o conjunto é igual a `ativos`;
;;                                           clique chama (aplicar! #{equipamentos}); presets do usuário têm botão ×
;; - form-salvar-preset(perfil equips)     -> hiccup : nome + "Salvar como preset" (id "p-<uuid>"); só habilita com nome e equipamento
(ns calistenia.app.presets-view
  (:require [reagent.core :as r]
            [calistenia.domain.presets :as pres]
            [calistenia.domain.registro :as reg]
            [calistenia.app.estado :refer [agora mudar-estado!]]))

(defn- gravar-presets! [perfil novo-perfil]
  (when (not= (:presets perfil) (:presets novo-perfil))
    (mudar-estado! reg/atualizar-perfil {:presets (:presets novo-perfil)} (agora))))

(defn chips-presets [perfil ativos aplicar!]
  [:div.chips
   (for [{:keys [id nome equipamentos embutido?]} (pres/todos perfil)]
     ^{:key (str id)}
     [:span.preset
      [:button.chip {:class (when (= equipamentos ativos) "on") :aria-pressed (= equipamentos ativos)
                     :on-click #(aplicar! equipamentos)}
       nome]
      (when-not embutido?
        [:button.chip-x {:aria-label (str "Remover preset " nome)
                         :on-click #(when (js/confirm (str "Remover o preset \"" nome "\"?"))
                                      (gravar-presets! perfil (pres/remover-preset perfil id)))}
         "×"])])])

(defn form-salvar-preset [perfil equips]
  (let [nome (r/atom "")]
    (fn [perfil equips]
      [:div.linha
       [:input.texto {:type "text" :value @nome :placeholder "Nome do preset" :maxLength 40
                      :aria-label "Nome do novo preset"
                      :on-change #(reset! nome (.. % -target -value))}]
       [:button.chip {:disabled (or (empty? equips) (empty? (.trim @nome)))
                      :on-click #(do (gravar-presets! perfil (pres/salvar-preset perfil @nome equips (str "p-" (random-uuid))))
                                     (reset! nome ""))}
        "Salvar como preset"]])))
