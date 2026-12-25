const paths = {
  copy: 'M8 8h12v13H8z M4 16H3V3h12v1',
  done: 'm4 12 5 5L20 6',
  refresh: 'M20 10a8 8 0 1 0 0 5 M20 4v6h-6',
  logout: 'M10 3H4v18h6 M9 12h12m-5-5 5 5-5 5',
  arrow: 'M4 12h16m-6-6 6 6-6 6',
  back: 'M20 12H4m6-6-6 6 6 6',
  lock: 'M6 10h12v11H6z M8 10V7a4 4 0 1 1 8 0v3 M12 14v2',
}

export function Icon({ name }: { name: keyof typeof paths }) {
  return <svg width="20" height="20" aria-hidden="true" viewBox="0 0 24 24" fill="none"
    stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
    <path d={paths[name]} />
  </svg>
}

export function Brand() {
  return <div className="brand">
    <svg width="36" height="36" viewBox="0 0 36 36" fill="none" aria-hidden="true">
      <rect width="36" height="36" rx="11" fill="#242041"/>
      <path d="M8 16c8 0 9-8 19-6" stroke="#c4b4ff" strokeWidth="4.5" strokeLinecap="round"/>
      <path d="M8 26c10 2 11-6 19-6" stroke="#fbad83" strokeWidth="4.5" strokeLinecap="round"/>
    </svg>
    ChannelFlow
  </div>
}

export function ConversationArt() {
  return <svg className="art" viewBox="0 0 400 275" fill="none" aria-hidden="true">
    <path d="M59 205C-3 246 53 300 114 224M307 58C361 5 405 65 341 107"
      stroke="#7661bb" strokeWidth="2" strokeDasharray="6 6"/>
    <g transform="rotate(-10 140 115)">
      <path d="M63 178C3 139 33 40 108 32L166 30C254 34 282 151 194 181C157 193 141 185 112 188L53 207Z"
        fill="#6345cf" stroke="#272040" strokeWidth="3"/>
      <path d="M63 168C3 129 33 30 108 22L166 20C254 24 282 141 194 171C157 183 141 175 112 178L53 197Z"
        fill="#8f76fa" stroke="#272040" strokeWidth="3"/>
      <ellipse cx="129" cy="92" rx="7" ry="14" fill="#272040"/>
      <ellipse cx="174" cy="92" rx="7" ry="14" fill="#272040"/>
      <path d="M140 116q12 12 24 0" stroke="#272040" strokeWidth="5" strokeLinecap="round"/>
    </g>
    <g transform="rotate(9 268 190)" stroke="#272040" strokeWidth="3" strokeLinejoin="round">
      <path d="M321 112c64 17 66 92 25 117l8 23-50-13h-50c-87-4-80-129 1-130Z" fill="#fc8c66"/>
      <path d="M321 103c64 17 66 92 25 117l8 23-50-13h-50c-87-4-80-129 1-130Z" fill="#ffbb92"/>
      <path d="M235 158q8-14 16 0m20 0q8-14 16 0m-37 15q12 14 23 0" strokeLinecap="round" strokeWidth="5"/>
      <path d="M226 168h10m52 0h10" stroke="#f17b60" strokeLinecap="round" strokeWidth="6"/>
    </g>
    <path d="m271 12 6 20 20 6-20 6-6 20-6-20-20-6 20-6zM151 201l5 16 16 5-16 5-5 16-5-16-16-5 16-5z"
      stroke="#272040" strokeWidth="2.5" strokeLinejoin="round" fill="#fff9df"/>
  </svg>
}
