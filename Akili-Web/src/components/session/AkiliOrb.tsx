import { useId } from 'react';
import { cn } from '@/lib/utils';

interface AkiliOrbProps {
  /** Couleur des jointures lumineuses (dépend de l'état de la séance). */
  glow: string;
  className?: string;
}

const CX = 100;
const CY = 100;
const R = 82;
/** Rayon d'un panneau hexagonal. */
const S = 25;

// Grille d'hexagones (pointe en haut) en coordonnées axiales autour du centre ;
// les panneaux du bord sont coupés par le cercle → effet "ballon facetté".
const cells: { x: number; y: number; shade: number }[] = [];
for (let q = -3; q <= 3; q++) {
  for (let r = -3; r <= 3; r++) {
    const ring = Math.max(Math.abs(q), Math.abs(r), Math.abs(q + r));
    if (ring > 3) continue;
    const x = CX + S * Math.sqrt(3) * (q + r / 2);
    const y = CY + S * 1.5 * r;
    cells.push({ x, y, shade: ring });
  }
}

const hexPoints = (x: number, y: number, size: number) =>
  [0, 1, 2, 3, 4, 5]
    .map((i) => {
      const a = ((60 * i - 90) * Math.PI) / 180;
      return `${x + size * Math.cos(a)},${y + size * Math.sin(a)}`;
    })
    .join(' ');

// Teintes bois : plus clair au centre, plus sombre vers le bord.
const woodShades = ['#D9B48A', '#CDA67B', '#BC9268', '#A97F56'];

/**
 * Mascotte AKILI : sphère en panneaux de bois hexagonaux, jointures lumineuses (DA des maquettes).
 * Version vectorielle simplifiée — à remplacer par l'asset final (3D/illustration) si l'équipe en fournit un.
 */
const AkiliOrb = ({ glow, className }: AkiliOrbProps) => {
  const uid = useId().replace(/:/g, '');
  const clipId = `akili-clip-${uid}`;
  const shadeId = `akili-shade-${uid}`;
  const glowId = `akili-glow-${uid}`;

  return (
    <svg viewBox="0 0 200 200" role="img" aria-label="AKILI" className={cn('animate-orb-breathe', className)}>
      <defs>
        <clipPath id={clipId}>
          <circle cx={CX} cy={CY} r={R} />
        </clipPath>
        <radialGradient id={shadeId} cx="38%" cy="32%" r="78%">
          <stop offset="0%" stopColor="#fff" stopOpacity={0.35} />
          <stop offset="55%" stopColor="#fff" stopOpacity={0} />
          <stop offset="100%" stopColor="#3B2614" stopOpacity={0.45} />
        </radialGradient>
        <filter id={glowId} x="-20%" y="-20%" width="140%" height="140%">
          <feGaussianBlur stdDeviation="2.2" result="blur" />
          <feMerge>
            <feMergeNode in="blur" />
            <feMergeNode in="SourceGraphic" />
          </feMerge>
        </filter>
      </defs>

      <ellipse cx={CX} cy={192} rx={52} ry={5} fill="#000" opacity={0.08} />

      <g clipPath={`url(#${clipId})`}>
        {/* Jointures : fond lumineux visible entre les panneaux */}
        <circle cx={CX} cy={CY} r={R} fill={glow} filter={`url(#${glowId})`} />
        {cells.map(({ x, y, shade }) => (
          <polygon key={`${x}-${y}`} points={hexPoints(x, y, S - 2.6)} fill={woodShades[shade]} />
        ))}
        <circle cx={CX} cy={CY} r={R} fill={`url(#${shadeId})`} />
      </g>

      <circle
        cx={CX}
        cy={CY}
        r={R}
        fill="none"
        stroke={glow}
        strokeOpacity={0.35}
        strokeWidth={4}
        filter={`url(#${glowId})`}
      />
    </svg>
  );
};

export default AkiliOrb;
