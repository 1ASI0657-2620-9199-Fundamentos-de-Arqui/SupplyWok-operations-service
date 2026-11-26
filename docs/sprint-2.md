# Sprint 2

Operations consume inventario y órdenes. Cada evento con messageId se registra en processed_events en la misma transacción que su efecto. Un error revierte ambos cambios. La llamada a Inventory usa un timeout de dos segundos y un circuito Resilience4j con una espera de diez segundos.

Los mensajes anteriores al Sprint 2 sin messageId mantienen el flujo de consumo previo. Después de agotar los reintentos, los rechazos quedan en la cola del servicio con sufijo .dlq. Revisar la causa antes de considerar un reenvío.
