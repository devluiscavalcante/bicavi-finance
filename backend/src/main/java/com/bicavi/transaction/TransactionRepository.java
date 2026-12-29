package com.bicavi.transaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// Regra: o código da aplicação só usa métodos que recebem userId
// (findById e findAll, herdados do JpaRepository, NÃO devem ser usados nos services).
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByIdAndUserId(Long id, Long userId);

    // JPQL: parecido com SQL, mas fala de entidades e atributos Java
    // (Transaction, t.occurredOn), não de tabelas e colunas.
    //
    // LEFT JOIN FETCH traz a categoria e o cartão na MESMA consulta (evita o problema N+1).
    // LEFT porque transações sem categoria também devem aparecer.
    //
    // user_id + intervalo meio-aberto [start, end): usa o índice
    // idx_transactions_user_occurred_on (user_id, occurred_on).
    @Query("""
            SELECT t FROM Transaction t
            LEFT JOIN FETCH t.category c
            LEFT JOIN FETCH t.card
            WHERE t.userId = :userId
              AND t.occurredOn >= :start AND t.occurredOn < :end
              AND (:categoryId IS NULL OR c.id = :categoryId)
            ORDER BY t.occurredOn DESC, t.id DESC
            """)
    List<Transaction> findInPeriod(Long userId, LocalDate start, LocalDate end, Long categoryId);

    // Receitas e despesas somadas por mês, para o gráfico de evolução.
    //
    // GROUP BY: o banco devolve UMA linha por mês, em vez de todas as transações.
    // SUM(CASE ...): uma única passada soma receitas e despesas em colunas separadas
    // (sem CASE, seriam duas consultas ou um GROUP BY também por tipo).
    // Mês sem nenhuma transação não gera linha: quem chama preenche com zero.
    @Query("""
            SELECT new com.bicavi.transaction.MonthlyTotals(
                YEAR(t.occurredOn), MONTH(t.occurredOn),
                SUM(CASE WHEN t.type = com.bicavi.transaction.TransactionType.INCOME THEN t.amount ELSE 0 END),
                SUM(CASE WHEN t.type = com.bicavi.transaction.TransactionType.EXPENSE THEN t.amount ELSE 0 END),
                SUM(CASE WHEN t.type = com.bicavi.transaction.TransactionType.EXPENSE AND t.paidOn IS NOT NULL THEN t.amount ELSE 0 END))
            FROM Transaction t
            WHERE t.userId = :userId
              AND t.occurredOn >= :start AND t.occurredOn < :end
            GROUP BY YEAR(t.occurredOn), MONTH(t.occurredOn)
            ORDER BY YEAR(t.occurredOn), MONTH(t.occurredOn)
            """)
    List<MonthlyTotals> sumByMonth(Long userId, LocalDate start, LocalDate end);

    // Parcelas da mesma compra DEPOIS da indicada (para "esta e as próximas").
    // userId no filtro, como em toda consulta: grupo de outro usuário não aparece.
    @Query("""
            SELECT t FROM Transaction t
            WHERE t.userId = :userId
              AND t.installmentGroup = :group
              AND t.installmentNumber > :number
            ORDER BY t.installmentNumber
            """)
    List<Transaction> findFollowingInstallments(Long userId, UUID group, Integer number);

    // Compras de um cartão no mês, ou seja, a fatura. Não filtra forma de
    // pagamento: o CHECK da V8 já garante que só compra no crédito tem cartão.
    @Query("""
            SELECT t FROM Transaction t
            JOIN FETCH t.card k
            LEFT JOIN FETCH t.category
            WHERE t.userId = :userId
              AND k.id = :cardId
              AND t.occurredOn >= :start AND t.occurredOn < :end
            ORDER BY t.occurredOn DESC, t.id DESC
            """)
    List<Transaction> findCardPurchasesInPeriod(Long userId, Long cardId, LocalDate start, LocalDate end);
}
