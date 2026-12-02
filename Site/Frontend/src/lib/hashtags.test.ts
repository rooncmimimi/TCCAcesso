import { describe, expect, it } from "vitest";
import { dividirComHashtags } from "./hashtags";

describe("dividirComHashtags", () => {
  it("sem hashtag, devolve o texto inteiro", () => {
    expect(dividirComHashtags("Olá, mundo")).toEqual([{ texto: "Olá, mundo" }]);
    expect(dividirComHashtags("")).toEqual([{ texto: "" }]);
  });

  it("separa cada hashtag com a tag sem o #", () => {
    expect(dividirComHashtags("Veja #Vagas e #VagasPCD hoje")).toEqual([
      { texto: "Veja " },
      { texto: "#Vagas", tag: "Vagas" },
      { texto: " e " },
      { texto: "#VagasPCD", tag: "VagasPCD" },
      { texto: " hoje" },
    ]);
  });

  it("acha no começo e no fim do texto e depois de quebra de linha", () => {
    const r = dividirComHashtags("#Início\nmeio\n#Fim");
    expect(r.filter((t) => t.tag).map((t) => t.tag)).toEqual(["Início", "Fim"]);
  });

  it("aceita acento e termina na pontuação", () => {
    expect(dividirComHashtags("#DiaDoSíndico!")).toEqual([{ texto: "#DiaDoSíndico", tag: "DiaDoSíndico" }, { texto: "!" }]);
  });

  it("números não são hashtag: #1 e #26", () => {
    expect(dividirComHashtags("#1 Marca Global, posição #26")).toEqual([{ texto: "#1 Marca Global, posição #26" }]);
  });

  it("não é hashtag no meio de uma palavra, num endereço nem com ## ou &#", () => {
    expect(dividirComHashtags("a#b")).toEqual([{ texto: "a#b" }]);
    expect(dividirComHashtags("https://site.com/p#secao")).toEqual([{ texto: "https://site.com/p#secao" }]);
    expect(dividirComHashtags("##dupla")).toEqual([{ texto: "##dupla" }]);
    expect(dividirComHashtags("&#x27;")).toEqual([{ texto: "&#x27;" }]);
  });
});
