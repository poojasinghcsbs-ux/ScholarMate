'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';

export default function Renewals() {
  const router = useRouter();
  useEffect(() => router.replace('/deadlines'), [router]);
  return null;
}
