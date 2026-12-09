;; CONTRATO DO MÓDULO: descrição + desenho de um item de treino, com fallback seguro — puro
;; - id-do-item(item)    -> id : :degrau (força) ou :complemento
;; - descricao-de(item)  -> {:texto :dicas [str] :pose família :quadros [q1 q2]}
;;   Sem descrição própria: texto genérico e pose do :padrao do item (ou :flexao se o item for antigo e sem :padrao).
(ns calistenia.domain.descricao
  (:require [calistenia.data.descricoes :refer [descricoes]]
            [calistenia.data.poses :refer [poses pose-padrao-do-padrao]]))

(def texto-generico "Execute com técnica controlada, no seu ritmo, e pare se sentir dor.")

(defn id-do-item [item] (or (:degrau item) (:complemento item)))

(defn descricao-de [item]
  (let [d       (get descricoes (id-do-item item))
        familia (if (contains? poses (:pose d))
                  (:pose d)
                  (get pose-padrao-do-padrao (:padrao item) :flexao))]
    {:texto   (or (:texto d) texto-generico)
     :dicas   (or (:dicas d) [])
     :pose    familia
     :quadros (get-in poses [familia :quadros])}))
