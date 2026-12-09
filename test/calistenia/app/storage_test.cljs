;; CONTRATO DO MÓDULO: testes de calistenia.app.storage (partes puras: desserializar/serializar, UI)
;; - perfil antigo ganha chaves novas; EDN corrompido vira nil/{}; UI descarta campos inválidos; ida e volta
(ns calistenia.app.storage-test
  (:require [clojure.test :refer [deftest is]]
            [calistenia.app.storage :as st]
            [calistenia.domain.registro :as reg]
            [calistenia.domain.sequencia :as sq]))

(deftest perfil-antigo-e-completado-ao-carregar
  (let [antigo (pr-str {:perfil {:dias-semana 4 :equipamentos #{:chao} :nivel-inicial {} :atualizado-em 1} :sessoes []})
        e (st/desserializar antigo)]
    (is (= 4 (get-in e [:perfil :dias-semana])))
    (is (= :forca (get-in e [:perfil :estilo])))
    (is (= {} (get-in e [:perfil :presets])))))

(deftest estado-ida-e-volta
  (is (= reg/estado-vazio (st/desserializar (st/serializar reg/estado-vazio)))))

(deftest estado-corrompido-vira-nil
  (is (nil? (st/desserializar "{:perfil")))
  (is (nil? (st/desserializar "42")))
  (is (nil? (st/desserializar (pr-str {:perfil 1 :sessoes []})))))

(def sessao {:id "s" :itens [{:padrao :core :unidade :reps :alvo {:series 2 :alvo 5 :minimo 2} :descanso 60}]})

(deftest ui-ida-e-volta-com-workout
  (let [w (sq/registrar-serie (sq/iniciar sessao 2 1000) 5 2000)
        ui {:equip-dia #{:chao :parede} :rascunho {0 {1 "8"}} :workout w}
        lido (st/desserializar-ui (pr-str ui))]
    (is (= ui lido))
    (is (= 60 (sq/restante (:workout lido) 2000)) "descanso continua após recarregar")))

(deftest ui-descarta-formatos-invalidos
  (is (= {} (st/desserializar-ui "lixo {")))
  (is (= {} (st/desserializar-ui "[1 2]")))
  (is (= {:equip-dia #{:chao}} (st/desserializar-ui (pr-str {:equip-dia #{:chao} :rascunho [1] :workout {:atual "x"}})))))
