;; CONTRATO DO MÓDULO: testes de calistenia.core.b64
;; - ida e volta com português (acentos), emoji, vazio, texto longo e base64 com quebras de linha
(ns calistenia.core.b64-test
  (:require [clojure.test :refer [deftest is]]
            [calistenia.core.b64 :as b64]))

(deftest ida-e-volta-utf8
  (doseq [s ["" "abc" "Flexão de ação, coração, pé" "😀 treino" (apply str (repeat 5000 "ç"))]]
    (is (= s (b64/decodificar (b64/codificar s))))))

(deftest conhecido
  (is (= "YWJj" (b64/codificar "abc")))
  (is (= "w6M=" (b64/codificar "ã"))))

(deftest ignora-quebras-de-linha-como-a-api-do-github
  (is (= "Flexão" (b64/decodificar "RmxleMOj\nbw=="))))
