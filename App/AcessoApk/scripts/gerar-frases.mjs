/**
 * Gera `app/src/main/java/com/acesso/app/recursos/FrasesTraduzidas.java` a partir de duas fontes:
 *   - as mensagens que o SERVIDOR escreve em português (Site/Frontend/src/i18n/frases/servidor.dados.ts);
 *   - as do APP que não vivem em res/values (scripts/frases-do-app.json).
 * Cada linha é [português, inglês, espanhol]; `{0}`, `{1}` marcam o trecho que varia.
 *
 *   node scripts/gerar-frases.mjs
 *
 * Rode de novo sempre que uma das duas fontes mudar, e confira o diff do arquivo gerado.
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const aqui = path.dirname(fileURLToPath(import.meta.url));
const raiz = path.resolve(aqui, "..");
const servidor = path.resolve(raiz, "../../Site/Frontend/src/i18n/frases/servidor.dados.ts");
const doApp = path.resolve(aqui, "frases-do-app.json");
const saida = path.resolve(raiz, "app/src/main/java/com/acesso/app/recursos/FrasesTraduzidas.java");

const frases = new Map(); // português -> [en, es]; as do app vencem as do servidor

for (const linha of fs.readFileSync(servidor, "utf8").split(/\r?\n/)) {
  const m = /^\s*(\[".*"\]),?\s*$/.exec(linha);
  if (!m) continue;
  const item = JSON.parse(m[1]);
  if (item.length === 3) frases.set(item[0], [item[1], item[2]]);
}
for (const item of JSON.parse(fs.readFileSync(doApp, "utf8"))) {
  if (item.length !== 3) throw new Error(`Linha inválida em frases-do-app.json: ${JSON.stringify(item)}`);
  frases.set(item[0], [item[1], item[2]]);
}

const java = (texto) =>
  `"${texto.replace(/\\/g, "\\\\").replace(/"/g, '\\"').replace(/\n/g, "\\n").replace(/\r/g, "\\r").replace(/\t/g, "\\t")}"`;

const todas = [...frases.entries()].sort((a, b) => a[0].localeCompare(b[0], "pt"));
const TAMANHO_DA_PARTE = 250; // cada parte vira um inicializador: o limite de uma classe Java é 64 KB por método
const partes = [];
for (let i = 0; i < todas.length; i += TAMANHO_DA_PARTE) partes.push(todas.slice(i, i + TAMANHO_DA_PARTE));

const corpo = partes
  .map(
    (parte, i) =>
      `    private static String[][] parte${i + 1}() {\n        return new String[][]{\n${parte
        .map(([pt, [en, es]]) => `            {${java(pt)}, ${java(en)}, ${java(es)}}`)
        .join(",\n")}\n        };\n    }`,
  )
  .join("\n\n");

const fonte = `package com.acesso.app.recursos;

/**
 * Traduções por frase: {@code {português, inglês, espanhol}}. GERADO por {@code scripts/gerar-frases.mjs}: não
 * edite à mão. Vem das mensagens que o servidor escreve em português (Site/Frontend/src/i18n/frases/servidor.dados.ts)
 * e das do app que não vivem em res/values (scripts/frases-do-app.json). {@code {0}}, {@code {1}} marcam o trecho
 * que varia.
 */
public final class FrasesTraduzidas {

    private FrasesTraduzidas() {
    }

    /** Todas as frases, em partes pequenas para caber no limite de tamanho de método do Java. */
    public static String[][] todas() {
        java.util.List<String[]> lista = new java.util.ArrayList<>(${todas.length});
${partes.map((_, i) => `        java.util.Collections.addAll(lista, parte${i + 1}());`).join("\n")}
        return lista.toArray(new String[0][]);
    }

${corpo}
}
`;

fs.writeFileSync(saida, fonte);
console.log(`${todas.length} frases em ${partes.length} partes -> ${path.relative(raiz, saida)}`);
