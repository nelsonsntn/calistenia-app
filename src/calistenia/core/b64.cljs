;; CONTRATO DO MÓDULO: base64 seguro para UTF-8 (btoa/atob puros quebram com "ã", "ç", etc.)
;; - codificar(texto)   -> str : UTF-8 -> base64
;; - decodificar(b64)   -> str : base64 (com ou sem quebras de linha) -> UTF-8
;; Usado pela API de conteúdo do GitHub (corpo PUT e leitura GET).
(ns calistenia.core.b64)

(defn codificar [texto]
  (let [bytes (.encode (js/TextEncoder.) texto)
        bloco 8192
        binario (apply str (for [i (range 0 (.-length bytes) bloco)]
                             (.apply (.-fromCharCode js/String) nil
                                     (.subarray bytes i (min (.-length bytes) (+ i bloco))))))]
    (js/btoa binario)))

(defn decodificar [b64]
  (let [binario (js/atob b64)
        bytes (js/Uint8Array. (.-length binario))]
    (dotimes [i (.-length binario)]
      (aset bytes i (.charCodeAt binario i)))
    (.decode (js/TextDecoder. "utf-8") bytes)))
