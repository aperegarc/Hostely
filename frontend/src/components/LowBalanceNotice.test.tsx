import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { LowBalanceNotice } from "./LowBalanceNotice";

function renderNotice(props: Parameters<typeof LowBalanceNotice>[0]) {
  return render(
    <MemoryRouter>
      <LowBalanceNotice {...props} />
    </MemoryRouter>,
  );
}

describe("LowBalanceNotice", () => {
  it("warns an empty wallet and links to the packs", () => {
    renderNotice({ balance: 0, unlockCost: 1 });
    expect(screen.getByText(/te has quedado sin créditos/i)).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Comprar créditos" })).toHaveAttribute("href", "/app/credits");
  });

  it("tells a low wallet how many connections are left", () => {
    renderNotice({ balance: 2, unlockCost: 1 });
    expect(screen.getByText(/te quedan 2 conexiones/i)).toBeInTheDocument();
  });

  it("uses the singular for a single connection", () => {
    renderNotice({ balance: 1, unlockCost: 1 });
    expect(screen.getByText(/te queda 1 conexión/i)).toBeInTheDocument();
  });

  it("can hide the link when the buyer is already on the packs page", () => {
    renderNotice({ balance: 0, unlockCost: 1, showLink: false });
    expect(screen.queryByRole("link")).not.toBeInTheDocument();
  });

  it("stays out of the way with enough credits, an unknown balance or a free showcase", () => {
    const { container, rerender } = renderNotice({ balance: 10, unlockCost: 1 });
    expect(container).toBeEmptyDOMElement();
    rerender(
      <MemoryRouter>
        <LowBalanceNotice balance={null} unlockCost={1} />
      </MemoryRouter>,
    );
    expect(container).toBeEmptyDOMElement();
    rerender(
      <MemoryRouter>
        <LowBalanceNotice balance={0} unlockCost={1} freeUnlocks />
      </MemoryRouter>,
    );
    expect(container).toBeEmptyDOMElement();
  });
});
