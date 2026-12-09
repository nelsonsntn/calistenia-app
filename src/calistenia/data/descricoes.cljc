;; CONTRATO DO MÓDULO: descrições curtas (texto próprio, pt-BR) e família de pose de cada exercício — dados puros
;; - descricoes : mapa id (degrau ou complemento) -> {:pose família :texto "1–2 frases" :dicas [str ...]}
;; Cobre todos os degraus de data.cadeias e todos os complementos de data.estilos (teste de cobertura garante).
;; Textos são orientações gerais de execução, não prescrição médica; "por lado" = repetir dos dois lados.
(ns calistenia.data.descricoes)

(defn- d [id pose texto & dicas]
  [id {:pose pose :texto texto :dicas (vec dicas)}])

(def descricoes
  (into {}
   [;; ---- flexões
    (d :flexao/parede :flexao-parede "Em pé, de frente para a parede, mãos na altura do peito: aproxime o peito da parede e empurre de volta." "Corpo em linha reta, calcanhares no chão." "Quanto mais longe os pés, mais difícil.")
    (d :flexao/inclinada :flexao-inclinada "Mãos num apoio firme (banco, mesa, barra), corpo reto: desça o peito até o apoio e empurre." "Cotovelos a cerca de 45° do tronco." "Apoio mais baixo = mais difícil.")
    (d :flexao/joelhos :flexao "Apoio nas mãos e nos joelhos com o tronco alinhado: desça o peito perto do chão e suba." "Quadril alinhado com ombros e joelhos." "Não deixe a lombar afundar.")
    (d :flexao/completa :flexao "Corpo reto da cabeça aos calcanhares: desça até o peito quase tocar o chão e empurre." "Abdômen e glúteos contraídos." "Olhar um pouco à frente, pescoço neutro.")
    (d :flexao/fechada :flexao "Flexão com as mãos mais próximas que a largura dos ombros, cotovelos junto ao corpo." "Foque em tríceps e controle na descida.")
    (d :flexao/diamante :flexao "Mãos juntas sob o peito formando um losango com polegares e indicadores; desça e empurre." "Se o punho incomodar, afaste um pouco as mãos.")
    (d :flexao/arqueiro :flexao "Mãos bem afastadas: desça sobre um braço enquanto o outro se estende ao lado; alterne." "Repetições contadas por lado." "Movimento lento e controlado.")
    (d :flexao/uma-mao-apoiada :flexao "Flexão sobre um braço com a outra mão apoiada num apoio elevado ou levemente no chão para ajudar." "Pés afastados para equilíbrio." "Reduza a ajuda aos poucos.")
    (d :flexao/uma-mao :flexao "Flexão sobre um único braço, pés afastados, quadril estável; repita nos dois lados." "Evite girar o tronco." "Só tente com a anterior bem dominada.")
    ;; ---- empurrar vertical
    (d :vertical/pike :pike "Quadril alto em V invertido: dobre os cotovelos levando a cabeça entre as mãos e empurre de volta." "Mãos na largura dos ombros." "Cotovelos para trás, não abertos.")
    (d :vertical/pike-elevada :pike "Pike com os pés num apoio elevado, aumentando a carga sobre os ombros." "Quadril sobre os ombros." "Desça devagar.")
    (d :vertical/parada-cabeca-parede :parada-mao "Apoie a cabeça e as mãos no chão formando um triângulo, pés na parede, e sustente." "Peso nas mãos, pouca carga no pescoço." "Respire; saia se sentir pressão no pescoço.")
    (d :vertical/parada-mao-parede :parada-mao "De costas ou de frente para a parede, sustente a parada de mão com o corpo alinhado." "Empurre o chão, ombros altos." "Abdômen contraído, sem arquear a lombar.")
    (d :vertical/flexao-parada-mao :parada-mao "Na parada de mão contra a parede, dobre os cotovelos levando a cabeça ao chão e empurre." "Descida lenta." "Tenha uma saída segura (sair rolando ou descendo um pé).")
    ;; ---- remadas
    (d :remada/alta :remada "Sob uma barra baixa ou mesa firme, corpo inclinado em pé: puxe o peito até a barra e desça controlando." "Corpo reto como uma prancha." "Aproxime as escápulas no fim.")
    (d :remada/padrao :remada "Corpo horizontal sob a barra, calcanhares no chão: puxe o peito até a barra." "Quadril alinhado, sem sentar." "Cotovelos próximos do corpo.")
    (d :remada/pes-elevados :remada "Remada australiana com os pés num apoio, deixando o corpo mais horizontal e mais pesado." "Mantenha o tronco rígido." "Suba e desça sem balançar.")
    (d :remada/uma-mao :remada "Remada com uma mão só (a outra apoia levemente); puxe com um braço e repita no outro lado." "Evite girar o tronco.")
    ;; ---- barra fixa
    (d :barra/pendurar :barra "Pendurado na barra com os ombros afastados das orelhas (escápulas ativas), sustentando por tempo." "Não deixe o ombro 'cair' para cima.")
    (d :barra/negativa :barra "Pule ou suba até o queixo passar da barra e desça o mais devagar possível, em 3 a 5 segundos." "Controle até os braços estenderem.")
    (d :barra/elastico :barra "Barra fixa com um elástico preso à barra sob os joelhos ou pés para ajudar a subir." "Elástico mais forte = mais ajuda." "Comece puxando as escápulas para baixo.")
    (d :barra/completa :barra "Pegada pronada na largura dos ombros: puxe até o queixo passar da barra e desça até estender os braços." "Sem balançar." "Peito em direção à barra.")
    (d :barra/fechada :barra "Barra fixa com pegada supinada (palmas voltadas para você): maior participação do bíceps." "Cotovelos para baixo e para trás.")
    (d :barra/arqueiro :barra "Pegada larga: puxe o corpo para um lado enquanto o outro braço fica estendido; alterne." "Repetições por lado." "Só depois de dominar a barra completa.")
    ;; ---- agachamentos
    (d :agacha/parcial :agachamento "Agache até onde mantiver a técnica (coxas a cerca de 45°) e suba." "Calcanhares no chão, joelhos na direção dos pés.")
    (d :agacha/livre :agachamento "Agachamento profundo sem carga: desça com a coluna neutra e suba empurrando o chão." "Peito aberto, joelhos alinhados com os pés." "Braços à frente ajudam no equilíbrio.")
    (d :agacha/bulgaro :agachamento "Pé de trás num apoio elevado, perna da frente faz o agachamento; troque de lado." "Tronco levemente inclinado." "Passo largo o bastante para o joelho não ultrapassar demais o pé.")
    (d :agacha/pistol-assistido :unilateral "Agachamento em uma perna só segurando num apoio (porta, barra, parede) para ajudar." "Use pouco apoio possível." "Repetições por perna.")
    (d :agacha/pistol :unilateral "Agachamento completo em uma perna, outra estendida à frente; suba sem ajuda." "Calcanhar no chão, braços à frente." "Repetições por perna.")
    ;; ---- ponte
    (d :ponte/curta :ponte "Deitado, joelhos dobrados e pés no chão: eleve o quadril contraindo glúteos e desça." "Pare no alinhamento ombro-quadril-joelho, sem arquear a lombar.")
    (d :ponte/uma-perna :ponte "Ponte glútea com uma perna estendida no ar; suba com a outra e troque." "Quadril nivelado, sem girar." "Repetições por perna.")
    (d :ponte/pes-elevados :ponte "Ponte com os pés num apoio elevado, aumentando a amplitude e a exigência dos posteriores." "Empurre pelos calcanhares.")
    (d :ponte/uma-perna-elevada :ponte "Ponte unilateral com o pé de apoio num banco ou caixa; eleve o quadril sem deixá-lo girar." "Repetições por perna." "Controle a descida.")
    ;; ---- core (flexão)
    (d :core/joelhos-deitado :deitado-pernas "Deitado, lombar no chão: leve os joelhos ao peito e retorne sem soltar a lombar." "Movimento lento." "Respire sem prender o ar.")
    (d :core/pernas-deitado :deitado-pernas "Deitado, pernas estendidas: eleve até a vertical e desça devagar sem arquear a lombar." "Se a lombar sair do chão, dobre um pouco os joelhos.")
    (d :core/hollow-body :deitado-pernas "Deitado, braços e pernas estendidos, ombros e pernas levemente fora do chão, lombar colada; sustente." "Forma de banana, lombar grudada no chão." "Se não segurar, dobre os joelhos.")
    (d :core/joelhos-pendurado :pendurado "Pendurado na barra, eleve os joelhos até o quadril passar de 90° e desça devagar." "Sem balançar." "Incline levemente a pelve.")
    (d :core/pernas-pendurado :pendurado "Pendurado, pernas estendidas: eleve até a altura do quadril ou mais, controlando a descida." "Escápulas ativas." "Sem impulso.")
    (d :core/l-sit :lsit "Apoiado nas paralelas (ou argolas) com os braços estendidos, eleve as pernas à frente e sustente." "Ombros baixos, braços travados." "Pode começar com os joelhos dobrados.")
    ;; ---- core anti-extensão
    (d :antiext/prancha-joelhos :prancha "Apoio nos antebraços e joelhos, tronco alinhado; sustente sem deixar a lombar afundar." "Abdômen e glúteos contraídos.")
    (d :antiext/prancha :prancha "Apoio nos antebraços e pontas dos pés, corpo reto; sustente respirando." "Cotovelos sob os ombros." "Não deixe o quadril subir nem cair.")
    (d :antiext/prancha-longa :prancha "Prancha com os braços adiantados em relação aos ombros, aumentando a alavanca; sustente." "Mantenha o corpo reto." "Reduza o tempo se a lombar ceder.")
    (d :antiext/body-saw :prancha "Em prancha, desloque o corpo para frente e para trás, deslizando sobre os antebraços." "Movimentos curtos e controlados." "Quadril estável.")
    (d :antiext/pes-elevados :prancha "Prancha com os pés num apoio elevado, transferindo mais peso para os ombros e o abdômen." "Corpo em linha reta.")
    (d :antiext/rollout-argolas :prancha "De joelhos, segurando argolas: estenda os braços à frente mantendo o corpo reto e volte." "Pare antes de a lombar arquear." "Quanto mais longe, mais difícil.")
    ;; ---- core anti-rotação
    (d :antirot/bird-dog :bird-dog "Em quatro apoios, estenda um braço e a perna oposta mantendo o tronco parado; troque." "Pelve e ombros nivelados." "Repetições por lado.")
    (d :antirot/prancha-toque :rotacao "Em prancha, toque um ombro com a mão oposta sem girar o quadril; alterne." "Pés um pouco afastados ajudam." "Repetições por lado.")
    (d :antirot/prancha-braco :rotacao "Em prancha, estenda um braço à frente e sustente sem deixar o quadril girar; troque." "Tempo por lado.")
    (d :antirot/prancha-braco-perna :rotacao "Em prancha, estenda um braço e a perna oposta ao mesmo tempo; sustente sem girar." "Tempo por lado." "Só com a anterior dominada.")
    (d :antirot/pallof :pallof "Em pé, de lado para um elástico ancorado: estenda os braços à frente resistindo à rotação e volte." "Tronco parado; repita dos dois lados." "Fique a uma distância que mantenha tensão.")
    ;; ---- core anti-flexão lateral
    (d :antilat/lateral-joelho :prancha-lateral "De lado, apoiado no antebraço e nos joelhos, eleve o quadril alinhando o corpo; sustente." "Tempo por lado." "Cotovelo sob o ombro.")
    (d :antilat/lateral :prancha-lateral "Prancha lateral com as pernas estendidas, corpo em linha reta; sustente." "Quadril alto." "Tempo por lado.")
    (d :antilat/lateral-elevacao :prancha-lateral "Na prancha lateral, eleve a perna de cima e desça devagar sem deixar o quadril cair." "Repetições por lado.")
    (d :antilat/lateral-pes-elevados :prancha-lateral "Prancha lateral com os pés sobre um apoio elevado, aumentando a exigência." "Corpo reto." "Tempo por lado.")
    (d :antilat/copenhagen :prancha-lateral "De lado, a perna de cima apoiada num banco e a de baixo no ar; eleve o quadril e sustente." "Comece com a perna de baixo dobrada se necessário." "Tempo por lado; trabalho forte para adutores.")
    ;; ---- complementos: mobilidade
    (d :comp/rot-toracica :bird-dog "Em quatro apoios, mão atrás da cabeça: gire o tronco abrindo o cotovelo para o teto e volte." "Gire pelas costelas, não pela lombar." "Repetições por lado.")
    (d :comp/pike-passagem :pike "Em pike, desloque o peso para frente e para trás, abrindo o ombro, devagar." "Amplitude confortável.")
    (d :comp/passagem-elastico :pallof "Com um elástico nas mãos, leve os braços estendidos da frente para trás por cima da cabeça e volte." "Pegada larga o bastante para não forçar o ombro.")
    (d :comp/scap-prancha :prancha "Em prancha de braços estendidos, aproxime e afaste as escápulas sem dobrar os cotovelos." "Movimento pequeno e controlado.")
    (d :comp/hang-ativo :barra "Pendurado na barra, alterne escápulas para baixo e relaxadas, girando levemente os ombros." "Mantenha-se firme na pegada." "Pare se sentir dor no ombro.")
    (d :comp/circulos-braco :pallof "Em pé, círculos amplos com os braços, para frente e para trás." "Ombros longe das orelhas.")
    (d :comp/agacha-profundo :agachamento "Agachamento profundo, sustente embaixo empurrando os joelhos para fora com os cotovelos." "Calcanhares no chão." "Apoie-se num suporte se precisar.")
    (d :comp/cossack :cossack "Pernas bem abertas: transfira o peso para um lado agachando nessa perna, outra estendida; alterne." "Pé da perna estendida pode apontar para cima." "Repetições por lado.")
    (d :comp/quadril-90-90 :cossack "Sentado com ambos os joelhos a 90°, gire o quadril trocando de lado sem usar as mãos." "Coluna ereta." "Repetições por lado.")
    (d :comp/gato-camelo :bird-dog "Em quatro apoios, alterne arredondar e arquear a coluna, em ritmo lento." "Acompanhe com a respiração.")
    ;; ---- complementos: flexibilidade
    (d :comp/peitoral-parede :flexao-parede "Mão e antebraço na parede, gire o corpo para o lado oposto até sentir o peito alongar; sustente." "Tempo por lado." "Sem dor aguda.")
    (d :comp/cao-baixo :pike "Em V invertido, empurre o peito em direção às coxas e o calcanhar ao chão; sustente." "Coluna longa e ombros abertos.")
    (d :comp/crianca :alongamento "Ajoelhado, sente nos calcanhares e leve os braços à frente, deixando o tronco descer." "Respire profundamente." "Costelas relaxadas.")
    (d :comp/pendurar-passivo :barra "Pendurado com os braços relaxados e o corpo solto, alongando os dorsais." "Mantenha a pegada firme." "Saia se sentir dor no ombro.")
    (d :comp/afundo-baixo :unilateral "Afundo profundo com o joelho de trás apoiado, empurrando o quadril à frente; sustente." "Tempo por lado." "Contraia o glúteo de trás.")
    (d :comp/pancake :alongamento "Sentado com as pernas abertas, incline o tronco à frente com a coluna longa; sustente." "Sem arredondar demais as costas." "Aumente a abertura aos poucos.")
    (d :comp/isquios :alongamento "Sentado com as pernas estendidas, incline o tronco à frente a partir do quadril; sustente." "Joelhos levemente dobrados se necessário.")
    (d :comp/cobra :ponte "Deitado de bruços, empurre as mãos e eleve o peito, abrindo a frente do corpo; sustente." "Ombros longe das orelhas." "Sem dor na lombar.")
    ;; ---- complementos: potência
    (d :comp/flexao-parede-explosiva :flexao-parede "De frente para a parede, empurre com força até as mãos saírem e amorteça ao voltar." "Poucas repetições, máxima velocidade." "Aterre com os cotovelos levemente dobrados.")
    (d :comp/flexao-explosiva :flexao-salto "Desça a flexão e empurre com força até as mãos saírem do chão; amorteça ao voltar." "Pare ao perder velocidade." "Pulsos aquecidos.")
    (d :comp/pike-explosiva :pike "Em pike, empurre com força para tirar as mãos do chão por instantes e amorteça." "Cabeça neutra.")
    (d :comp/remada-explosiva :remada "Remada australiana puxando o mais rápido possível, descendo controlado." "Quanto mais rápido a subida, melhor; desça devagar.")
    (d :comp/barra-explosiva :barra "Puxe com velocidade máxima a barra para o peito, controle a descida." "Poucas repetições." "Sem balanço excessivo.")
    (d :comp/agacha-salto :salto "Agache e salte o mais alto possível; aterre macio com os joelhos dobrados." "Amorteça com todo o pé." "Pare a série ao perder altura.")
    (d :comp/salto-caixa :salto "Salte em cima de uma caixa firme com os dois pés e desça caminhando." "Caixa estável e baixa no início." "Aterre macio.")
    (d :comp/salto-distancia :salto "Salto em distância parado: balance os braços, salte à frente e aterre macio." "Estabilize antes do próximo.")
    (d :comp/tuck-jump :salto "Salte puxando os joelhos ao peito e aterre macio; recomece só ao estabilizar." "Poucas repetições." "Superfície que amorteça.")]))
