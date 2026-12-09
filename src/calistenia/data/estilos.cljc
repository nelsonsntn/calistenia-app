;; CONTRATO DO MÓDULO: estilos de treino e complementos (mobilidade/flexibilidade/potência) — dados puros
;; - complementos : mapa padrão -> [complemento ...]; complemento = {:id :nome :categoria :unidade :alvo
;;                  {:series :alvo :minimo} :requer [#{equip}..] :descanso s}. Sem :cadeia: NÃO movem a progressão.
;; - estilos      : mapa id -> {:nome :descricao :forca? :antes [categoria] :depois [categoria]
;;                  :descanso-mult :tempo :aquecimento}
;;   :antes/:depois = categorias de complemento antes/depois do exercício de força do padrão;
;;   :forca? false = só complementos (mobilidade + potência); :aquecimento nil = aquecimento padrão.
;; Julgamento de projeto: "flexibilidade + potência" ficou de fora (alongamento prolongado antes de esforço
;; explosivo tende a reduzir o desempenho); "mobilidade + potência" cobre esse espaço.
;; Potência: poucas repetições, descanso longo, nunca até a falha; começa em variações de baixo impacto.
(ns calistenia.data.estilos)

(defn- c [id nome categoria unidade series alvo minimo requer descanso]
  {:id id :nome nome :categoria categoria :unidade unidade
   :alvo {:series series :alvo alvo :minimo minimo} :requer requer :descanso descanso})

(def ^:private chao [#{:chao}])
(def ^:private barra [#{:barra-fixa} #{:argolas}])
(def ^:private apoio [#{:banco} #{:degrau} #{:mesa}])

(def ^:private crianca (c :comp/crianca "Alongamento de dorsal em posição de criança" :flexibilidade :seg 2 30 15 chao 30))

(def complementos
  {:empurrar-h
   [(c :comp/rot-toracica "Rotação torácica em quatro apoios (por lado)" :mobilidade :reps 2 8 4 chao 30)
    (c :comp/peitoral-parede "Alongamento de peitoral na parede (por lado)" :flexibilidade :seg 2 30 15 [#{:parede}] 30)
    (c :comp/flexao-parede-explosiva "Flexão de parede explosiva" :potencia :reps 3 6 3 [#{:parede}] 90)
    (c :comp/flexao-explosiva "Flexão explosiva (mãos saem do chão)" :potencia :reps 3 4 2 chao 90)]

   :empurrar-v
   [(c :comp/pike-passagem "Pike lento com passagem de ombros" :mobilidade :reps 2 8 4 chao 30)
    (c :comp/passagem-elastico "Passagem de ombro com elástico" :mobilidade :reps 2 10 5 [#{:elastico}] 30)
    (c :comp/cao-baixo "Cão olhando para baixo (ombros)" :flexibilidade :seg 2 30 15 chao 30)
    (c :comp/pike-explosiva "Flexão pike explosiva" :potencia :reps 3 5 2 chao 90)]

   :puxar-h
   [(c :comp/scap-prancha "Flexão escapular em prancha" :mobilidade :reps 2 10 5 chao 30)
    crianca
    (c :comp/remada-explosiva "Remada australiana explosiva" :potencia :reps 3 5 2 [#{:barra-baixa} #{:argolas} #{:mesa}] 90)]

   :puxar-v
   [(c :comp/hang-ativo "Pendurado ativo com rotação de ombros" :mobilidade :seg 2 20 8 barra 30)
    (c :comp/circulos-braco "Círculos amplos de braço" :mobilidade :reps 2 10 5 chao 30)
    (c :comp/pendurar-passivo "Pendurado passivo (alongar dorsais)" :flexibilidade :seg 2 30 15 barra 30)
    crianca
    (c :comp/barra-explosiva "Barra fixa explosiva" :potencia :reps 3 3 1 [#{:barra-fixa}] 120)]

   :pernas
   [(c :comp/agacha-profundo "Agachamento profundo com pausa" :mobilidade :seg 2 30 15 chao 30)
    (c :comp/cossack "Cossack alternado (por lado)" :mobilidade :reps 2 8 4 chao 30)
    (c :comp/afundo-baixo "Afundo baixo estático (por lado)" :flexibilidade :seg 2 30 15 chao 30)
    (c :comp/agacha-salto "Agachamento com salto" :potencia :reps 3 6 3 chao 90)
    (c :comp/salto-caixa "Salto em caixa" :potencia :reps 3 5 2 apoio 90)]

   :dobradica
   [(c :comp/quadril-90-90 "Mobilidade de quadril 90/90 (por lado)" :mobilidade :reps 2 8 4 chao 30)
    (c :comp/pancake "Abertura de pernas sentado (pancake)" :flexibilidade :seg 2 40 20 chao 30)
    (c :comp/isquios "Flexão de tronco sentado (isquiotibiais)" :flexibilidade :seg 2 30 15 chao 30)
    (c :comp/salto-distancia "Salto em distância parado" :potencia :reps 3 5 2 chao 90)]

   :core
   [(c :comp/gato-camelo "Gato-camelo" :mobilidade :reps 2 10 5 chao 30)
    (c :comp/cobra "Cobra (extensão de coluna)" :flexibilidade :seg 2 30 15 chao 30)
    (c :comp/tuck-jump "Salto com joelhos ao peito" :potencia :reps 3 5 2 chao 90)]})

(def estilos
  {:forca
   {:nome "Força"
    :descricao "Progressões de força com descanso padrão. É o estilo base do app."
    :forca? true :antes [] :depois [] :descanso-mult 1.0 :tempo nil :aquecimento nil}

   :mobilidade-forca
   {:nome "Mobilidade + Força"
    :descricao "Um exercício de mobilidade da mesma região antes de cada exercício de força; em bi-set, a mobilidade preenche o descanso."
    :forca? true :antes [:mobilidade] :depois [] :descanso-mult 0.8
    :tempo "Descida lenta (3 s) e pausa de 2 s na amplitude máxima."
    :aquecimento ["Círculos de pescoço, ombros e quadril (2 min)"
                  "Gato-camelo e rotações torácicas (2 min)"
                  "Agachamento profundo com apoio, subindo e descendo devagar (2 min)"]}

   :flexibilidade-forca
   {:nome "Flexibilidade + Força"
    :descricao "Força primeiro; ao final de cada padrão, um alongamento ativo mantido na amplitude final."
    :forca? true :antes [] :depois [:flexibilidade] :descanso-mult 1.0
    :tempo "Use a amplitude completa; no alongamento, contraia os músculos que sustentam a posição."
    :aquecimento nil}

   :potencia-forca
   {:nome "Potência + Força"
    :descricao "Um movimento explosivo de poucas repetições antes da série de força, com descanso maior."
    :forca? true :antes [:potencia] :depois [] :descanso-mult 1.5
    :tempo "Explosivo na subida; pare a série quando a velocidade cair ou a técnica piorar. Nunca até a falha."
    :aquecimento ["Mobilidade de punhos, ombros e tornozelos (2 min)"
                  "Saltinhos leves e skipping no lugar (1 min)"
                  "Prancha ou hollow body leve (2 x 20 s)"]}

   :mobilidade-potencia
   {:nome "Mobilidade + Potência"
    :descricao "Sem blocos de força: alterna mobilidade ativa e movimentos explosivos leves. Bom para dias de baixa fadiga."
    :forca? false :antes [:mobilidade] :depois [:potencia] :descanso-mult 1.0
    :tempo "Qualidade antes de volume: aterrisse macio e pare ao perder o controle."
    :aquecimento ["Mobilidade de punhos, ombros, quadril e tornozelos (3 min)"
                  "Saltinhos leves e skipping no lugar (1 min)"]}})

(def ordem-estilos [:forca :mobilidade-forca :flexibilidade-forca :potencia-forca :mobilidade-potencia])
