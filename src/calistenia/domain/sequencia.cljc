;; CONTRATO DO MÓDULO: sequência de um workout guiado (solo/bi-set/tri-set) e sua máquina de estado — pura
;; Item de sessão: {:padrao :slot :unidade :alvo {:series ..} :descanso} (outros campos são ignorados aqui).
;; - agrupar(itens n)            -> [[idx ..] ..] : blocos de 1/2/3 itens; antagonistas primeiro; itens com o mesmo
;;                                  :slot contíguo (ex.: força + complemento) nunca se separam
;; - passos(itens blocos)        -> [{:item :serie :bloco :pos :em-bloco :descanso-apos}] : ordem de execução;
;;                                  transição curta dentro do bloco, descanso cheio ao fim da rodada, 0 no último
;; - iniciar(sessao n agora)     -> estado {:sessao :n :blocos :passos :atual :fim-descanso :reps :iniciado-em}
;; - registrar-serie(st valor agora) -> estado : grava reps/segundos (nil = não informado), avança, inicia descanso
;; - restante(st agora) -> s ; descanso-vencido?(st agora) -> bool ; pular-descanso(st) ; ajustar-descanso(st delta-s agora)
;; - terminado?(st) ; passo-atual(st) ; bloco-atual(st) -> [idx ..] ; progresso(st) -> {:feitos :total :bloco :blocos}
;; - para-feitas(st)             -> sessão com :feitas preenchido (mesmo formato do registro manual)
;; Relógio entra como argumento (ms); nada de estado global.
(ns calistenia.domain.sequencia
  (:require [clojure.set :as set]))

(def transicao-s 15)
(def descanso-padrao {:reps 90 :seg 60})

(defn- classe [{:keys [padrao]}]
  (case padrao
    (:empurrar-h :empurrar-v) :empurrar
    (:puxar-h :puxar-v)       :puxar
    (:pernas :dobradica)      :inferior
    :core                     :core
    nil))

(def ^:private antagonista {:empurrar :puxar :puxar :empurrar :inferior :core :core :inferior})

(defn- unidades
  "Índices contíguos que compartilham :slot formam uma unidade indivisível."
  [itens]
  (reduce (fn [acc i]
            (let [slot (:slot (nth itens i))
                  ult  (peek acc)]
              (if (and slot ult (= slot (:slot (nth itens (peek ult)))))
                (conj (pop acc) (conj ult i))
                (conj acc [i]))))
          [] (range (count itens))))

(defn- classes-de [itens unids]
  (set (keep #(classe (nth itens %)) (apply concat unids))))

(defn- proxima [itens bloco restantes folga]
  (let [usadas (classes-de itens bloco)
        antag  (set/difference (set (keep antagonista usadas)) usadas)
        rank   (fn [u] (let [c (classes-de itens [u])]
                         (cond (seq (set/intersection c antag))     0
                               (empty? (set/intersection c usadas)) 1
                               :else                                2)))]
    (->> restantes (filter #(<= (count %) folga)) (sort-by rank) first)))

(defn- remover-primeira [restantes u]
  (let [[antes depois] (split-with #(not= u %) restantes)]
    (vec (concat antes (rest depois)))))

(defn- montar-bloco [itens n restantes]
  (loop [bloco [(first restantes)] resto (vec (next restantes))]
    (let [folga (- n (count (apply concat bloco)))
          prox  (when (pos? folga) (proxima itens bloco resto folga))]
      (if prox
        (recur (conj bloco prox) (remover-primeira resto prox))
        [(vec (apply concat bloco)) resto]))))

(defn agrupar [itens n]
  (if (<= n 1)
    (mapv vector (range (count itens)))
    (loop [restantes (unidades itens) blocos []]
      (if (empty? restantes)
        blocos
        (let [[bloco resto] (montar-bloco itens n restantes)]
          (recur resto (conj blocos bloco)))))))

;; ---------- passos
(defn- series-item [item] (get-in item [:alvo :series] 1))

(defn- descanso-item [item]
  (or (:descanso item) (get descanso-padrao (:unidade item) 90)))

(defn- passos-do-bloco [itens b bloco]
  (let [rodadas (apply max (map #(series-item (nth itens %)) bloco))]
    (for [r (range rodadas)
          :let [ativos (filterv #(< r (series-item (nth itens %))) bloco)
                ultimo (dec (count ativos))
                cheio  (apply max (map #(descanso-item (nth itens %)) ativos))]
          [k i] (map-indexed vector ativos)]
      {:item i :serie r :bloco b :pos k :em-bloco (count ativos)
       :descanso-apos (if (< k ultimo) transicao-s cheio)})))

(defn passos [itens blocos]
  (let [todos (vec (mapcat (fn [b bloco] (passos-do-bloco itens b bloco))
                           (range) blocos))]
    (if (empty? todos)
      todos
      (assoc-in todos [(dec (count todos)) :descanso-apos] 0))))

;; ---------- máquina de estado
(defn iniciar [sessao n agora]
  (let [itens  (:itens sessao)
        blocos (agrupar itens n)]
    {:sessao sessao :n n :blocos blocos :passos (passos itens blocos)
     :atual 0 :fim-descanso nil :reps {} :iniciado-em agora}))

(defn terminado? [st] (>= (:atual st) (count (:passos st))))

(defn passo-atual [st] (get (:passos st) (:atual st)))

(defn bloco-atual [st]
  (when-let [p (passo-atual st)] (get (:blocos st) (:bloco p))))

(defn registrar-serie [st valor agora]
  (if (terminado? st)
    st
    (let [p      (passo-atual st)
          v      (when (and (number? valor) (>= valor 0)) valor)
          reps   (if v (assoc (:reps st) [(:item p) (:serie p)] v) (:reps st))
          depois (inc (:atual st))
          d      (:descanso-apos p)]
      (assoc st :reps reps :atual depois
             :fim-descanso (when (and (pos? d) (< depois (count (:passos st))))
                             (+ agora (* 1000 d)))))))

(defn restante [st agora]
  (if-let [f (:fim-descanso st)]
    (max 0 (quot (+ (- f agora) 999) 1000))
    0))

(defn descanso-vencido? [st agora]
  (boolean (and (:fim-descanso st) (>= agora (:fim-descanso st)))))

(defn pular-descanso [st] (assoc st :fim-descanso nil))

(defn ajustar-descanso [st delta-s agora]
  (if-let [f (:fim-descanso st)]
    (let [nf (+ f (* 1000 delta-s))]
      (assoc st :fim-descanso (when (> nf agora) nf)))
    st))

(defn progresso [st]
  (let [total (count (:passos st))
        p     (passo-atual st)]
    {:feitos (min (:atual st) total) :total total
     :bloco (when p (inc (:bloco p))) :blocos (count (:blocos st))}))

(defn para-feitas [st]
  (let [sessao (:sessao st)]
    (assoc sessao :itens
           (vec (map-indexed
                 (fn [i item]
                   (assoc item :feitas
                          (->> (range (series-item item))
                               (keep #(get (:reps st) [i %]))
                               vec)))
                 (:itens sessao))))))
