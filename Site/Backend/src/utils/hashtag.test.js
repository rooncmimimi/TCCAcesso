import { describe, expect, it } from "vitest";
import { padraoDeHashtag } from "./hashtag.js";

// O padrão é POSIX (Postgres); estas classes e âncoras valem igual numa RegExp do JS.
const acha = (tag, texto) => {
    const padrao = padraoDeHashtag(tag);
    return padrao ? new RegExp(padrao).test(texto) : false;
};

describe("padraoDeHashtag", () => {
    it("acha a hashtag como palavra inteira, no começo, no meio e no fim do texto", () => {
        expect(acha("vagas", "#vagas")).toBe(true);
        expect(acha("vagas", "novas #vagas hoje")).toBe(true);
        expect(acha("vagas", "veja #vagas.")).toBe(true);
        expect(acha("vagas", "linha 1\n#vagas\nlinha 3")).toBe(true);
    });

    it("não pega um prefixo de outra hashtag nem uma palavra sem #", () => {
        expect(acha("vagas", "#vagaspcd")).toBe(false);
        expect(acha("vagas", "novas vagas")).toBe(false);
        expect(acha("vagas", "a#vagas")).toBe(false);
    });

    it("não diferencia maiúsculas nem acentos (o texto vem de acesso_normalizar)", () => {
        expect(acha("DiaDoSíndico", "#diadosindico")).toBe(true);
        expect(acha("#Vagas", "#vagas")).toBe(true);
    });

    it("recusa o que não é hashtag e limpa o que poderia virar padrão perigoso", () => {
        expect(padraoDeHashtag("")).toBeNull();
        expect(padraoDeHashtag(undefined)).toBeNull();
        expect(padraoDeHashtag("123")).toBeNull();
        expect(padraoDeHashtag("a.*(")).toBe("(^|[^a-z0-9_])#a($|[^a-z0-9_])");
        expect(padraoDeHashtag("a|b)")).toBe("(^|[^a-z0-9_])#ab($|[^a-z0-9_])");
    });
});
