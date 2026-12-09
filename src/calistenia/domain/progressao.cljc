;; CONTRATO DO MÓDULO: regras puras de progressão — nível atual DERIVADO do histórico de sessões
;; - executavel?(degrau equips)            -> bool : algum conjunto de :requer ⊆ equips
;; - degrau-executavel(degraus idx equips) -> idx|nil : maior degrau executável <= idx (nunca sobe)
;; - resultado-item(item)                  -> :sucesso|:falha|:neutro : execução vs. snapshot :alvo
;; - niveis(cadeias regras perfil sessoes) -> {cadeia-id {:idx :sucessos :falhas}} : dobra sobre as sessões
;; Item registrado: {:cadeia :degrau :alvo {:series :alvo :minimo} :feitas [n ...]} (snapshot da prescrição).
;; Sessões apagadas (:apagado? true) são ignoradas; ordem cronológica = [:data :id].
;; Item sem :feitas (não realizado) é ignorado: não conta como falha nem quebra a sequência de sucessos.
(ns calistenia.domain.progressao
  (:require [clojure.set :as set]))

(defn executavel? [degrau equips]
  (boolean (some #(set/subset? % equips) (:requer degrau))))

(defn degrau-executavel [degraus idx equips]
  (let [topo (min idx (dec (count degraus)))]
    (first (filter #(executavel? (nth degraus %) equips)
                   (range topo -1 -1)))))

(defn resultado-item [{:keys [alvo feitas]}]
  (let [{:keys [series minimo] meta :alvo} alvo
        batidas (count (filter #(>= % meta) feitas))]
    (cond
      (empty? feitas)                    :neutro
      (>= batidas series)                :sucesso
      (< (reduce max 0 feitas) minimo)   :falha
      :else                              :neutro)))

(defn- zerar [estado] (assoc estado :sucessos 0 :falhas 0))

(defn- passo [regras degraus estado item]
  (let [{:keys [idx sucessos falhas]} estado
        topo (dec (count degraus))]
    (if (not= (:degrau item) (:id (nth degraus idx)))
      (zerar estado)
      (case (resultado-item item)
        :sucesso (let [s (inc sucessos)]
                   (if (and (>= s (:sessoes-para-avancar regras)) (< idx topo))
                     {:idx (inc idx) :sucessos 0 :falhas 0}
                     (assoc estado :sucessos s :falhas 0)))
        :falha   (let [f (inc falhas)]
                   (if (and (>= f (:falhas-para-recuar regras)) (pos? idx))
                     {:idx (dec idx) :sucessos 0 :falhas 0}
                     (assoc estado :falhas f :sucessos 0)))
        :neutro  (zerar estado)))))

(defn- ativas-em-ordem [sessoes]
  (->> sessoes
       (remove :apagado?)
       (sort-by (juxt :data :id))))

(defn niveis [cadeias regras perfil sessoes]
  (let [ordenadas (ativas-em-ordem sessoes)]
    (into {}
          (for [[cid {:keys [degraus]}] cadeias
                :let [inicial (-> (get-in perfil [:nivel-inicial cid] 0)
                                  (max 0)
                                  (min (dec (count degraus))))
                      itens (->> ordenadas
                                 (mapcat :itens)
                                 (filter #(= cid (:cadeia %)))
                                 (filter #(seq (:feitas %))))]]
            [cid (reduce #(passo regras degraus %1 %2)
                         {:idx inicial :sucessos 0 :falhas 0}
                         itens)]))))
