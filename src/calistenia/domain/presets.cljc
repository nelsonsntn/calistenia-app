;; CONTRATO DO MÓDULO: presets de equipamento (embutidos + do usuário) — funções puras sobre o perfil
;; - todos(perfil)                       -> [{:id :nome :equipamentos :embutido?}] : embutidos primeiro, depois do usuário
;; - buscar(perfil id)                   -> preset|nil
;; - salvar-preset(perfil nome equips id)-> perfil : cria/atualiza em :presets (nome em branco ou sem equip = inalterado)
;; - remover-preset(perfil id)           -> perfil : só remove do usuário (embutidos são imutáveis)
;; - equipamentos-do-preset(perfil id)   -> #{..}|nil
;; ids de usuário são strings (vêm do app); ids embutidos são keywords. Relógio/uuid entram como argumento.
(ns calistenia.domain.presets
  (:require [clojure.string :as str]
            [calistenia.data.presets :refer [presets-embutidos]]))

(defn todos [perfil]
  (vec (concat
        (for [[id p] presets-embutidos] (assoc p :id id :embutido? true))
        (for [[id p] (sort-by (comp :nome val) (:presets perfil))] (assoc p :id id :embutido? false)))))

(defn buscar [perfil id]
  (first (filter #(= id (:id %)) (todos perfil))))

(defn salvar-preset [perfil nome equips id]
  (let [nome (some-> nome str/trim)]
    (if (or (str/blank? nome) (empty? equips) (contains? presets-embutidos id))
      perfil
      (assoc-in perfil [:presets id] {:nome nome :equipamentos (set equips)}))))

(defn remover-preset [perfil id]
  (update perfil :presets dissoc id))

(defn equipamentos-do-preset [perfil id]
  (:equipamentos (buscar perfil id)))
