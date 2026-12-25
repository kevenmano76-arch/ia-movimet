# 👁️ VigIA — seu assistente que enxerga o mundo

App Android (APK) estilo Jarvis: aponte a câmera, o VigIA **rastreia tudo ao redor**, destaca os objetos na tela e **fala em português brasileiro** o que são.

> Exemplo: aponte para uma tomada → o VigIA destaca e fala: *"Tomada elétrica no padrão brasileiro NBR 14136, três furos. Provável voltagem entre 110 e 220 volts — no Ceará, 220 volts."* 🔌

## ✨ O que o VigIA faz (v1)

- 🎬 **Entrada cinematográfica** — quadrados do "bunker de dados" deslizam acelerando, ficam brancos, a luz explode e revela o nome **vigIA** (vig laranja, IA laranja)
- 🔋 **Carregamento do bunker de dados** — 100% local, funciona **sem internet**
- 📷 **Câmera com rastreio em tempo real** — objetos, rostos e mãos
- 🎯 **Foco inteligente** — não foca em tudo; segure o celular parado alguns segundos diante de um objeto e ele foca
- 👆 **Toque para pesquisar** — toque no objeto e o VigIA fala "Pesquisando…" e conta o que é, pra que serve e como usar
- 📏 **Distância estimada** e aviso de **objeto perigoso ou não** embaixo de cada quadrado
- 👤 **Rostos registrados** — analisa o rosto, você coloca um nome, ele tira uma foto e guarda; tudo na Central, com botão editar
- 😊 **Status do rosto** — feliz, normal, entediado, possível raiva (estimativas), idade e homem/mulher estimados
- 🐾 **Animais** — qual animal é e comportamento estimado (calmo, normal, agressivo)
- ✋ **Rastreio das mãos** — pontos conectados como os "poros" do rosto
- 🗣️ **Falar com VigIA** — chat por texto ou voz, com **chat de voz** ligável (ele fala tudo que rastreia)
- 📱 **Modo em pé / modo deitado** — selo discreto na tela
- 🎛️ **Central** (botão no topo) — Configurações (modo dark preto / light branco e mais), Rostos registrados, Como funciona e **Apoie o projeto** (Pix Nubank)
- ⚠️ Alerta de objetos perigosos (faca, tesoura, tomada, escada, piscina, fogo…)

## 📦 Como baixar e instalar o APK

1. Abra a página [**Releases**](../../releases) deste repositório no seu celular
2. Baixe o `app-debug.apk` da versão mais recente
3. Toque no arquivo baixado e permita a instalação quando o Android pedir

O APK é compilado automaticamente pelo **GitHub Actions** a cada atualização (aba *Actions* → artefato `VigIA-APK`).

## 🛠️ Tecnologia

- **Kotlin** + Jetpack Compose
- **CameraX** (câmera em tempo real)
- **ML Kit** (visão computacional offline: objetos, rótulos de cena, rostos, pose/mãos)
- **TTS pt-BR** (voz brasileira nativa do Android)
- GitHub Actions compilando o APK na nuvem

## 🆕 Novidades da v1.1 (correções)

- 🛡️ **Anti-falsos-positivos**: detecção rigorosa — um objeto só aparece se for detectado de forma estável por vários quadros seguidos. Apontou pro nada → nada aparece.
- 🔌 **Tomada identificada corretamente** (sem virar "remédio"): só o rótulo de maior confiança e estável nomeia o objeto
- ✋ **Rastreio das mãos melhorado**: modelo preciso de pose, pontos conectados (pulso → dedos) e só com pessoa real na cena
- 🤫 **Sem fala de "modo deitado / modo em pé"** (virou apenas um selo discreto na tela)
- 🚫 **Zoom do rosto removido** e rosto fantasma corrigido: rosto só aparece se for real, grande o suficiente e estável
- 🎛️ Nova configuração **"Detecção rigorosa"** (ligada por padrão)
- 🗣️ Voz com intervalos educados — sem spam de falas

## 🗺️ Próximas versões (v2)

- Reconhecimento automático dos rostos registrados (embeddings faciais)
- Idade e sexo com modelos de IA treinados
- Conversa com IA generativa na nuvem (opcional)
- ARCore para ancorar rótulos em 3D

---
Feito com 🧡 no Ceará.
