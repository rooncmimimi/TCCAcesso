import { afterEach, describe, expect, it, vi } from "vitest";
import { cleanup, render, screen } from "@testing-library/react";

/**
 * No texto de uma publicação, "@Nome" marcado leva ao perfil e "#tag" leva às publicações com a
 * hashtag, os dois como links em verde. O roteador é simulado: cada Link vira um <a> com o destino.
 */

vi.mock("@tanstack/react-router", () => ({
  Link: ({ to, params, children, className }: { to: string; params?: Record<string, string>; children: React.ReactNode; className?: string }) => (
    <a href={Object.entries(params ?? {}).reduce((rota, [k, v]) => rota.replace(`$${k}`, v), to)} className={className}>
      {children}
    </a>
  ),
}));
vi.mock("@/hooks/useSessao", () => ({ useSessao: () => ({ usuario: { id: "eu" } }) }));

const { TextoComMencoes } = await import("./TextoComMencoes");

afterEach(cleanup);

describe("TextoComMencoes", () => {
  it("transforma o @Nome marcado em link para o perfil e a #tag em link para a hashtag", () => {
    render(
      <p>
        <TextoComMencoes
          texto="Parabéns @Grupo Carrefour Brasil! #PartiuReciclar"
          mencoes={[{ usuarioId: "c1", nome: "Grupo Carrefour Brasil" }]}
        />
      </p>,
    );

    const perfil = screen.getByRole("link", { name: "@Grupo Carrefour Brasil" });
    expect(perfil).toHaveAttribute("href", "/perfil/c1");
    expect(perfil.className).toContain("text-primary");

    const hashtag = screen.getByRole("link", { name: "#PartiuReciclar" });
    expect(hashtag).toHaveAttribute("href", "/hashtag/PartiuReciclar");
    expect(hashtag.className).toContain("text-primary");
  });

  it("mantém o texto comum, sem link, e não transforma número em hashtag", () => {
    const { container } = render(
      <p>
        <TextoComMencoes texto="#1 Marca Global, posição #26 e e-mail a@b.com" mencoes={[]} />
      </p>,
    );

    expect(screen.queryAllByRole("link")).toHaveLength(0);
    expect(container.textContent).toBe("#1 Marca Global, posição #26 e e-mail a@b.com");
  });

  it("sem marcações (texto traduzido), as hashtags continuam links e o @ fica como texto", () => {
    render(
      <p>
        <TextoComMencoes texto="Thanks @Grupo Carrefour Brasil #Vagas" />
      </p>,
    );

    expect(screen.getAllByRole("link")).toHaveLength(1);
    expect(screen.getByRole("link", { name: "#Vagas" })).toHaveAttribute("href", "/hashtag/Vagas");
  });
});
