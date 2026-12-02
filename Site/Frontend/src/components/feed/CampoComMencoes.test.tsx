import { useState } from "react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { Mencao } from "@/types";

/**
 * Digitar "@" numa publicação abre a lista de perfis; escolher um deixa "@Nome" no texto e guarda a
 * marcação (que vai junto com a publicação). Apagar o nome tira a marcação. Serviço simulado.
 */

const { perfisParaMarcar } = vi.hoisted(() => ({ perfisParaMarcar: vi.fn() }));

vi.mock("@/services/publico.service", () => ({ buscaService: { perfisParaMarcar } }));

const { CampoComMencoes } = await import("./CampoComMencoes");

const CARREFOUR = { id: "c1", nome: "Grupo Carrefour Brasil", fotoPerfil: null, tipoUsuario: "empresa", detalhe: "Varejo alimentar" };
const CASA = { id: "c2", nome: "Casa Carrefour", fotoPerfil: null, tipoUsuario: "candidato", detalhe: null };

let ultimas: Mencao[] = [];

function Tela() {
  const [texto, setTexto] = useState("");
  const [mencoes, setMencoes] = useState<Mencao[]>([]);
  ultimas = mencoes;
  return <CampoComMencoes id="campo" aria-label="Publicação" value={texto} onChange={setTexto} mencoes={mencoes} onMencoesChange={setMencoes} />;
}

function renderizar() {
  const cliente = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={cliente}>
      <Tela />
    </QueryClientProvider>,
  );
  return screen.getByLabelText("Publicação") as HTMLTextAreaElement;
}

function digitar(campo: HTMLTextAreaElement, texto: string) {
  fireEvent.change(campo, { target: { value: texto, selectionStart: texto.length, selectionEnd: texto.length } });
}

beforeEach(() => {
  vi.resetAllMocks();
  perfisParaMarcar.mockResolvedValue([CARREFOUR, CASA]);
});
afterEach(cleanup);

describe("CampoComMencoes", () => {
  it("abre a lista ao digitar @ e busca o que vem depois dele", async () => {
    const campo = renderizar();
    digitar(campo, "Parabéns @Carre");

    expect(await screen.findByRole("listbox", { name: /perfis para marcar/i })).toBeInTheDocument();
    expect(screen.getAllByRole("option")).toHaveLength(2);
    expect(perfisParaMarcar).toHaveBeenCalledWith("Carre");
  });

  it("não abre a lista sem @ nem com e-mail", async () => {
    const campo = renderizar();
    digitar(campo, "escreva para ana@site");

    await new Promise((r) => setTimeout(r, 300));
    expect(screen.queryByRole("listbox")).toBeNull();
    expect(perfisParaMarcar).not.toHaveBeenCalled();
  });

  it("Enter escolhe o primeiro perfil: o texto ganha @Nome e a marcação é guardada", async () => {
    const campo = renderizar();
    digitar(campo, "Parabéns @Carre");
    await screen.findByRole("listbox");

    fireEvent.keyDown(campo, { key: "Enter" });

    await waitFor(() => expect(campo.value).toBe("Parabéns @Grupo Carrefour Brasil "));
    expect(ultimas).toEqual([{ usuarioId: "c1", nome: "Grupo Carrefour Brasil" }]);
    expect(screen.queryByRole("listbox")).toBeNull();
  });

  it("as setas trocam a opção ativa e o campo aponta para ela", async () => {
    const campo = renderizar();
    digitar(campo, "@Carre");
    await screen.findByRole("listbox");

    const [primeira, segunda] = screen.getAllByRole("option");
    expect(primeira).toHaveAttribute("aria-selected", "true");
    expect(campo).toHaveAttribute("aria-activedescendant", primeira.id);

    fireEvent.keyDown(campo, { key: "ArrowDown" });

    expect(segunda).toHaveAttribute("aria-selected", "true");
    expect(campo).toHaveAttribute("aria-activedescendant", segunda.id);
  });

  it("clicar numa opção também escolhe o perfil", async () => {
    const campo = renderizar();
    digitar(campo, "@Carre");
    fireEvent.mouseDown((await screen.findAllByRole("option"))[1]);

    await waitFor(() => expect(campo.value).toBe("@Casa Carrefour "));
    expect(ultimas).toEqual([{ usuarioId: "c2", nome: "Casa Carrefour" }]);
  });

  it("Esc fecha só a lista e deixa o texto", async () => {
    const campo = renderizar();
    digitar(campo, "@Carre");
    await screen.findByRole("listbox");

    fireEvent.keyDown(campo, { key: "Escape" });

    expect(screen.queryByRole("listbox")).toBeNull();
    expect(campo.value).toBe("@Carre");
  });

  it("apagar o @Nome do texto tira a marcação", async () => {
    const campo = renderizar();
    digitar(campo, "@Carre");
    await screen.findByRole("listbox");
    fireEvent.keyDown(campo, { key: "Enter" });
    await waitFor(() => expect(ultimas).toHaveLength(1));

    digitar(campo, "Grupo Carrefour Brasil ");

    await waitFor(() => expect(ultimas).toEqual([]));
  });

  it("anuncia a quantidade de perfis achados para leitor de tela", async () => {
    const campo = renderizar();
    digitar(campo, "@Carre");

    expect(await screen.findByText(/2 perfis encontrados/)).toBeInTheDocument();
  });
});
