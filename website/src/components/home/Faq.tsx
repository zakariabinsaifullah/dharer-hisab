import { Accordion } from "radix-ui";
import { Plus } from "lucide-react";

export default function Faq({ items }: { items: { q: string; a: string }[] }) {
  return (
    <Accordion.Root type="single" collapsible defaultValue="0" className="divide-y divide-line border-y border-line">
      {items.map((it, i) => (
        <Accordion.Item key={i} value={String(i)} className="group">
          <Accordion.Header>
            <Accordion.Trigger className="flex w-full items-center gap-6 py-6 text-left font-display text-xl font-semibold tracking-tight transition hover:text-emerald sm:text-[22px]">
              <span className="flex-1">{it.q}</span>
              <span className="grid size-10 shrink-0 place-items-center rounded-full border border-line transition-all duration-300 group-data-[state=open]:rotate-45 group-data-[state=open]:border-emerald group-data-[state=open]:bg-emerald group-data-[state=open]:text-white">
                <Plus size={18} />
              </span>
            </Accordion.Trigger>
          </Accordion.Header>
          <Accordion.Content className="overflow-hidden data-[state=closed]:animate-[acc-up_.3s_ease] data-[state=open]:animate-[acc-down_.35s_cubic-bezier(.16,1,.3,1)]">
            <p className="max-w-2xl pb-7 pr-16 text-[16.5px] leading-relaxed text-muted">{it.a}</p>
          </Accordion.Content>
        </Accordion.Item>
      ))}
    </Accordion.Root>
  );
}
