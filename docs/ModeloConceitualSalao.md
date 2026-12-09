# Modelo Conceitual — Salão da Elisete

O diagrama abaixo representa as entidades, os relacionamentos e as cardinalidades do modelo conceitual do sistema, atualizado conforme a implementação final da aplicação.

![Modelo conceitual do Salão da Elisete](image/ModeloConceitualSalao.png)

## Observações

As entidades **Horário_Funcionamento** e **Email** são independentes, destinadas, respectivamente, ao armazenamento das configurações de funcionamento do estabelecimento e ao registro das comunicações realizadas pelo sistema.

Embora sejam utilizadas nas regras de negócio da aplicação, essas entidades não possuem relacionamentos diretos com as demais entidades na estrutura de dados implementada. Por esse motivo, são representadas isoladamente no diagrama.

Os atributos das entidades foram omitidos do diagrama para preservar sua organização visual e facilitar a leitura. Seu detalhamento está disponível no documento `AtributosEntidades.md`.
