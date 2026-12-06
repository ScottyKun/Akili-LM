/** Pastille « Bientôt » sur une action pas encore ouverte (même principe que la prise de photo). */
const ComingSoonBadge = ({ className = '' }: { className?: string }) => (
  <span className={`rounded-full bg-brand/15 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-brand ${className}`}>
    Bientôt
  </span>
);

export default ComingSoonBadge;
