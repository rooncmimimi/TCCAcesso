export type TrechoComHashtag = { texto: string; tag?: undefined } | { texto: string; tag: string };

/**
 * Divide o texto em trechos comuns e hashtags. Uma hashtag é "#" mais letras, números ou "_", começa
 * uma palavra (não é o meio de "a#b" nem de um endereço) e tem ao menos uma letra: "#1" e "#26" são
 * números ("#1 Marca Global"), não hashtags. `tag` vem sem o "#".
 */
export function dividirComHashtags(texto: string): TrechoComHashtag[] {
  const trechos: TrechoComHashtag[] = [];
  let cursor = 0;

  for (const achado of texto.matchAll(/(^|[^\p{L}\p{N}_&/#])#([\p{L}\p{N}_]{1,50})(?![\p{L}\p{N}_])/gu)) {
    const tag = achado[2];
    if (!/\p{L}/u.test(tag)) continue;
    const inicio = (achado.index ?? 0) + achado[1].length;
    if (inicio > cursor) trechos.push({ texto: texto.slice(cursor, inicio) });
    trechos.push({ texto: `#${tag}`, tag });
    cursor = inicio + tag.length + 1;
  }

  if (cursor < texto.length) trechos.push({ texto: texto.slice(cursor) });
  return trechos.length > 0 ? trechos : [{ texto }];
}
