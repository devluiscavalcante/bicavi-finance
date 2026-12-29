import { useEffect, useRef, useState } from 'react'
import { formatMoney } from '../../format'
import { ArrowDown, ArrowUp, BarChart } from '../../icons'
import type { MonthlySummaryResponse } from '../../types'

// Saldo do mês em destaque, com o total de receitas e de despesas
// e quanto das despesas já foi pago. Tocar no saldo abre a evolução mês a mês.
export function MonthHero({ summary, onOpenTrend }: {
  summary: MonthlySummaryResponse
  onOpenTrend: () => void
}) {
  return (
    <section className="hero reveal">
      {/* span e não p: dentro de <button> só vale conteúdo "de linha". */}
      <button type="button" className="hero-balance-btn" onClick={onOpenTrend}>
        <small>Saldo disponível <BarChart /><span className="sr-only">, ver a evolução</span></small>
        <AnimatedBalance balance={summary.balance} />
      </button>
      <div className="hero-row">
        <div className="hero-stat">
          <ArrowUp />
          <div>
            <small>Receitas</small>
            <strong>{formatMoney(summary.totalIncome)}</strong>
          </div>
        </div>
        <div className="hero-stat">
          <ArrowDown />
          <div>
            <small>Despesas</small>
            <strong>{formatMoney(summary.totalExpense)}</strong>
          </div>
        </div>
      </div>
      {summary.totalExpense > 0 && (
        <div className="hero-paid">
          <div className="hero-paid-bar">
            {/* Proporção só para a largura; os valores exibidos vêm prontos da API. */}
            <span style={{ width: `${(summary.totalPaid / summary.totalExpense) * 100}%` }} />
          </div>
          <div className="hero-paid-labels">
            <small>Pago <strong>{formatMoney(summary.totalPaid)}</strong></small>
            <small>A pagar <strong>{formatMoney(summary.totalToPay)}</strong></small>
          </div>
        </div>
      )}
    </section>
  )
}

function AnimatedBalance({ balance }: { balance: number }) {
  const [displayed, setDisplayed] = useState(balance)
  const current = useRef(balance)

  useEffect(() => {
    // Se outro pagamento chegar durante a animação, continue do valor visível.
    const from = current.current
    if (from === balance) return

    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)')
    const start = performance.now()
    let frame: number

    function tick(now: number) {
      const progress = reducedMotion.matches ? 1 : Math.min(1, Math.max(0, now - start) / 600)
      const remaining = (1 - progress) ** 3
      current.current = progress === 1 ? balance : balance + (from - balance) * remaining
      setDisplayed(current.current)
      if (progress < 1) frame = requestAnimationFrame(tick)
    }

    frame = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(frame)
  }, [balance])

  return (
    <span className="hero-balance">
      <span aria-hidden="true">{formatMoney(displayed)}</span>
      <span className="sr-only" aria-live="polite">{formatMoney(balance)}</span>
    </span>
  )
}
