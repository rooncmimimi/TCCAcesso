import { describe, expect, it } from "vitest";

import { CODIGOS_DE_ACAO, rotuloDaAcao, rotuloDoValor } from "./rotulos";

describe("rótulos dos valores do banco", () => {
  it("começam em maiúscula, sem sublinhado", () => {
    expect(rotuloDoValor("hibrido")).toBe("Híbrido");
    expect(rotuloDoValor("em_analise")).toBe("Em análise");
    expect(rotuloDaAcao("aprovar_empresa")).toBe("Aprovar empresa");

    for (const codigo of CODIGOS_DE_ACAO) expect(rotuloDaAcao(codigo), codigo).toMatch(/^\p{Lu}[^_]*$/u);
  });

  it("deixam legível o que ainda não conhecem", () => {
    expect(rotuloDoValor("algo_novo")).toBe("Algo novo");
  });
});
