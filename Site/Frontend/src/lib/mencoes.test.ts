import { describe, expect, it } from "vitest";
import { adicionarMencao, dividirComMencoes, inserirMencao, MAX_MENCOES, mencaoEmDigitacao, mencoesPresentes } from "./mencoes";

describe("mencaoEmDigitacao", () => {
  it("acha o termo logo depois do @, inclusive com espaço (nomes têm espaço)", () => {
    expect(mencaoEmDigitacao("Parabéns @Grupo Car", 19)).toEqual({ inicio: 9, termo: "Grupo Car" });
    expect(mencaoEmDigitacao("@a", 2)).toEqual({ inicio: 0, termo: "a" });
  });

  it("só abre com o @ no começo de uma palavra: e-mail não conta", () => {
    expect(mencaoEmDigitacao("escreva para ana@site", 21)).toBeNull();
    expect(mencaoEmDigitacao("(@Ana", 5)).toEqual({ inicio: 1, termo: "Ana" });
  });

  it("não abre com arroba solta, depois de quebra de linha nem com o termo grande demais", () => {
    expect(mencaoEmDigitacao("me encontre @ ", 14)).toBeNull();
    expect(mencaoEmDigitacao("@Ana\nolá", 8)).toBeNull();
    expect(mencaoEmDigitacao(`@${"a".repeat(80)}`, 81)).toBeNull();
  });

  it("um @Nome já escolhido não abre a lista de novo", () => {
    const m = [{ usuarioId: "c", nome: "Grupo Carrefour Brasil" }];
    expect(mencaoEmDigitacao("Oi @Grupo Carrefour Brasil ", 27, m)).toBeNull();
    expect(mencaoEmDigitacao("Oi @Grupo Carrefour Brasil", 26, m)).toBeNull();
    // mas outro @ no mesmo texto continua funcionando
    expect(mencaoEmDigitacao("Oi @Grupo Carrefour Brasil e @Ana", 33, m)).toEqual({ inicio: 29, termo: "Ana" });
  });

  it("olha só o texto antes do cursor", () => {
    expect(mencaoEmDigitacao("@Ana e depois", 4)).toEqual({ inicio: 0, termo: "Ana" });
  });
});

describe("inserirMencao", () => {
  it("troca o trecho digitado por @Nome e um espaço, e posiciona o cursor depois", () => {
    expect(inserirMencao("Parabéns @Gru", 9, 13, "Grupo Carrefour Brasil")).toEqual({
      texto: "Parabéns @Grupo Carrefour Brasil ",
      cursor: 33,
    });
  });

  it("não duplica o espaço quando já havia um depois do cursor", () => {
    expect(inserirMencao("oi @Gru pessoal", 3, 7, "Grupo").texto).toBe("oi @Grupo pessoal");
  });
});

describe("mencoesPresentes e adicionarMencao", () => {
  const ana = { usuarioId: "1", nome: "Ana" };
  const beto = { usuarioId: "2", nome: "Beto" };

  it("tira a marcação cujo @Nome foi apagado do texto", () => {
    expect(mencoesPresentes("Oi @Ana", [ana, beto])).toEqual([ana]);
  });

  it("não repete o mesmo perfil e respeita o limite", () => {
    expect(adicionarMencao([ana], ana)).toEqual([ana]);
    const muitas = Array.from({ length: MAX_MENCOES }, (_, i) => ({ usuarioId: String(i), nome: `P${i}` }));
    const r = adicionarMencao(muitas, beto);
    expect(r).toHaveLength(MAX_MENCOES);
    expect(r.at(-1)).toEqual(beto);
  });
});

describe("dividirComMencoes", () => {
  const carrefour = { usuarioId: "c", nome: "Grupo Carrefour Brasil" };

  it("sem marcações, devolve o texto inteiro", () => {
    expect(dividirComMencoes("Olá", [])).toEqual([{ texto: "Olá" }]);
    expect(dividirComMencoes("Olá", undefined)).toEqual([{ texto: "Olá" }]);
  });

  it("separa o @Nome em trecho próprio, com o id do perfil", () => {
    expect(dividirComMencoes("Obrigado, @Grupo Carrefour Brasil! Até logo.", [carrefour])).toEqual([
      { texto: "Obrigado, " },
      { texto: "@Grupo Carrefour Brasil", usuarioId: "c" },
      { texto: "! Até logo." },
    ]);
  });

  it("acha todas as ocorrências, no começo e no fim do texto", () => {
    const r = dividirComMencoes("@Ana e @Ana", [{ usuarioId: "1", nome: "Ana" }]);
    expect(r.filter((t) => t.usuarioId)).toHaveLength(2);
  });

  it("só marca palavra inteira: não pega o começo de outro nome nem o fim de um e-mail", () => {
    const ana = [{ usuarioId: "1", nome: "Ana" }];
    expect(dividirComMencoes("@Ananias", ana)).toEqual([{ texto: "@Ananias" }]);
    expect(dividirComMencoes("x@Ana.com", ana)).toEqual([{ texto: "x@Ana.com" }]);
  });

  it("o nome mais longo ganha do mais curto que está dentro dele", () => {
    const r = dividirComMencoes("@Grupo Carrefour Brasil", [{ usuarioId: "g", nome: "Grupo Carrefour" }, carrefour]);
    expect(r).toEqual([{ texto: "@Grupo Carrefour Brasil", usuarioId: "c" }]);
  });

  it("ignora a marcação que não está no texto (por exemplo, depois da tradução)", () => {
    expect(dividirComMencoes("Thanks, Grupo Carrefour Brasil!", [carrefour])).toEqual([{ texto: "Thanks, Grupo Carrefour Brasil!" }]);
  });
});
