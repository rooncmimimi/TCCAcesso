/**
 * Expressão regular (Postgres, sobre o texto já sem acentos e em minúsculas, como devolve
 * `acesso_normalizar`) que acha "#tag" como palavra inteira. A tag, depois de normalizada, só tem
 * letras, números e "_", então entra no padrão sem escape. `null` quando não sobra nenhuma letra
 * ("#1" é um número, não uma hashtag).
 */
export function padraoDeHashtag(bruta) {
    const tag = String(bruta ?? "")
        .replace(/^#/, "")
        .normalize("NFD")
        .replace(/\p{Diacritic}/gu, "")
        .toLowerCase()
        .replace(/[^a-z0-9_]/g, "")
        .slice(0, 50);

    if (!/[a-z]/.test(tag)) {
        return null;
    }

    return `(^|[^a-z0-9_])#${tag}($|[^a-z0-9_])`;
}
