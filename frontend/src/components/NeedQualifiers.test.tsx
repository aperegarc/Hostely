import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { NeedQualifiers } from "./NeedQualifiers";
import { need } from "../test/fixtures";

describe("NeedQualifiers", () => {
  it("renders nothing when the hostelero gave no qualifiers", () => {
    const { container } = render(<NeedQualifiers need={need()} />);
    expect(container).toBeEmptyDOMElement();
  });

  it("shows every qualifier the hostelero declared", () => {
    render(<NeedQualifiers need={need({ urgency: "NOW", monthlySpend: "FROM_300_TO_1000", switchReason: "PRICE" })} />);
    expect(screen.getByText("Lo necesito ya")).toBeInTheDocument();
    expect(screen.getByText("300–1.000 €/mes")).toBeInTheDocument();
    expect(screen.getByText("Busco mejor precio")).toBeInTheDocument();
  });
});
