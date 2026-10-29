import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { MailDeliveryNote } from "./MailDeliveryNote";
import { opportunity } from "../test/fixtures";
import type { PublicOpportunity } from "../api/types";

type Mail = PublicOpportunity["mail"];

describe("MailDeliveryNote", () => {
  it("only mentions Mailpit when the server says mail is captured locally", () => {
    const sent = { unlocked: true, introductionSent: true };
    const { rerender } = render(
      <MailDeliveryNote item={opportunity({ ...sent, mail: { localCapture: false, sentTo: "bar@x.es" } as Mail })} />,
    );
    expect(screen.queryByText(/Mailpit/)).not.toBeInTheDocument();
    expect(screen.getByText("bar@x.es")).toBeInTheDocument();

    rerender(<MailDeliveryNote item={opportunity({ ...sent, mail: undefined })} />);
    expect(screen.queryByText(/Mailpit/)).not.toBeInTheDocument();

    rerender(
      <MailDeliveryNote
        item={opportunity({ ...sent, mail: { localCapture: true, inboxUrl: "http://localhost:8025" } as Mail })}
      />,
    );
    expect(screen.getByRole("link", { name: /Mailpit/ })).toHaveAttribute("href", "http://localhost:8025");
  });
});
