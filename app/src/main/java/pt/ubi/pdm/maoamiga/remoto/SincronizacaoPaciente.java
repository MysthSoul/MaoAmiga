package pt.ubi.pdm.maoamiga.remoto;

import android.content.Context;
import android.util.Log;

import androidx.annotation.WorkerThread;

import pt.ubi.pdm.maoamiga.alarmes.Agendador;
import pt.ubi.pdm.maoamiga.data.BaseDados;
import pt.ubi.pdm.maoamiga.data.dao.LembreteDao;
import pt.ubi.pdm.maoamiga.data.dao.LugarDao;
import pt.ubi.pdm.maoamiga.data.entity.Lembrete;
import pt.ubi.pdm.maoamiga.data.entity.Lugar;
import pt.ubi.pdm.maoamiga.data.entity.Registo;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Lado do paciente: mantém a cópia dos dados no Firestore para os cuidadores.
 * <p>
 * A Room continua a ser a fonte de verdade no telemóvel do paciente (a app funciona sem rede).
 * Envia: lembretes (com o lugar, nos por local), respostas e alertas. Recebe: os lembretes criados,
 * alterados ou eliminados pelo cuidador, que são aplicados à Room e voltam a agendar os avisos;
 * um lugar escolhido pelo cuidador no mapa é criado nos lugares do paciente.
 * Sem cuidador ligado não faz nada. O Firestore guarda os envios feitos sem rede e manda-os
 * quando a ligação volta.
 */
public final class SincronizacaoPaciente {

    private static final String TAG = "Sincronizacao";
    private static final long DIAS_DE_HISTORICO_ENVIADOS = 7;
    private static final long TEMPO_MAXIMO_PEDIDO_S = 30;

    private SincronizacaoPaciente() {
    }

    /** uid do paciente, ou null se não houver cuidador ligado (então nada é enviado). */
    private static String pacienteLigado(Context context) {
        return Papel.pacienteLigado(context) ? CaminhosFirestore.uid() : null;
    }

    /** Garante que o lembrete tem idRemoto. Chamar antes de o inserir na Room. */
    public static void prepararIdRemoto(Lembrete lembrete) {
        if (lembrete.idRemoto == null) {
            lembrete.idRemoto = UUID.randomUUID().toString();
        }
    }

    // ---------- Envio ----------

    @WorkerThread
    public static void enviarLembrete(Context context, Lembrete lembrete) {
        String uid = pacienteLigado(context);
        if (uid == null || lembrete.idRemoto == null) {
            return;
        }
        CaminhosFirestore.lembretes(uid).document(lembrete.idRemoto)
                .set(ConversorRemoto.lembreteParaMapa(lembrete, lugarDoLembrete(context, lembrete),
                        ConversorRemoto.AUTOR_PACIENTE))
                .addOnFailureListener(e -> Log.w(TAG, "Lembrete não enviado", e));
    }

    public static void eliminarLembrete(Context context, String idRemoto) {
        String uid = pacienteLigado(context);
        if (uid == null || idRemoto == null) {
            return;
        }
        CaminhosFirestore.lembretes(uid).document(idRemoto).delete()
                .addOnFailureListener(e -> Log.w(TAG, "Eliminação não enviada", e));
    }

    public static void enviarRegisto(Context context, Registo registo, Lembrete lembrete) {
        String uid = pacienteLigado(context);
        if (uid == null || lembrete.idRemoto == null) {
            return;
        }
        CaminhosFirestore.registos(uid).add(ConversorRemoto.registoParaMapa(registo, lembrete.idRemoto))
                .addOnFailureListener(e -> Log.w(TAG, "Registo não enviado", e));
    }

    /** Avisa os cuidadores de que uma ocorrência ficou sem resposta. */
    public static void enviarAlerta(Context context, Lembrete lembrete, long previsto) {
        String uid = pacienteLigado(context);
        if (uid == null || lembrete.idRemoto == null) {
            return;
        }
        CaminhosFirestore.alertas(uid)
                .add(ConversorRemoto.alertaParaMapa(lembrete, previsto, System.currentTimeMillis()))
                .addOnFailureListener(e -> Log.w(TAG, "Alerta não enviado", e));
    }

    /** Depois de aceitar o primeiro cuidador: envia os lembretes e o histórico recente. */
    @WorkerThread
    public static void enviarTudo(Context context) {
        BaseDados db = BaseDados.obter(context);
        for (Lembrete lembrete : db.lembreteDao().obterTodosSync()) {
            if (lembrete.idRemoto == null) {
                prepararIdRemoto(lembrete);
                db.lembreteDao().atualizar(lembrete);
            }
            enviarLembrete(context, lembrete);
        }
        long desde = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(DIAS_DE_HISTORICO_ENVIADOS);
        for (Registo registo : db.registoDao().obterDesdeSync(desde)) {
            Lembrete lembrete = db.lembreteDao().obterPorIdSync(registo.lembreteId);
            if (lembrete != null) {
                enviarRegisto(context, registo, lembrete);
            }
        }
    }

    // ---------- Receção ----------

    /** Recebe as alterações do cuidador em tempo real enquanto a app está aberta. */
    public static ListenerRegistration ouvir(Context context) {
        String uid = pacienteLigado(context);
        if (uid == null) {
            return null;
        }
        Context app = context.getApplicationContext();
        return CaminhosFirestore.lembretes(uid).addSnapshotListener((resultado, erro) -> {
            if (resultado != null) {
                List<DocumentSnapshot> documentos = resultado.getDocuments();
                BaseDados.EXECUTOR.execute(() -> aplicar(app, documentos));
            } else if (erro != null) {
                Log.w(TAG, "Sem acesso aos lembretes remotos", erro);
            }
        });
    }

    /** Versão para tarefas em segundo plano (SincronizarWorker): pede tudo uma vez e espera. */
    @WorkerThread
    public static boolean puxar(Context context) {
        String uid = pacienteLigado(context);
        if (uid == null) {
            return true;
        }
        try {
            QuerySnapshot resultado = Tasks.await(CaminhosFirestore.lembretes(uid).get(),
                    TEMPO_MAXIMO_PEDIDO_S, TimeUnit.SECONDS);
            aplicar(context, resultado.getDocuments());
            return true;
        } catch (Exception e) {
            // Sem rede ou sem resposta: o WorkManager volta a tentar mais tarde
            Log.w(TAG, "Sincronização falhou", e);
            return false;
        }
    }

    /**
     * Aplica à Room o que o cuidador mudou. Ignora o que foi o próprio paciente a escrever e as
     * versões mais antigas do que a local (se os dois mudaram, fica a alteração mais recente).
     */
    @WorkerThread
    static void aplicar(Context context, List<DocumentSnapshot> documentos) {
        LembreteDao dao = BaseDados.obter(context).lembreteDao();
        for (DocumentSnapshot documento : documentos) {
            Map<String, Object> dados = documento.getData();
            if (dados == null || !ConversorRemoto.alteradoPeloCuidador(dados)) {
                continue;
            }
            Lembrete local = dao.obterPorIdRemotoSync(documento.getId());

            if (ConversorRemoto.eliminado(dados)) {
                if (local != null) {
                    Agendador.cancelar(context, local.id);
                    dao.eliminar(local);
                }
                documento.getReference().delete();
                continue;
            }

            Lembrete remoto = ConversorRemoto.mapaParaLembrete(dados, documento.getId(), 0);
            Lugar lugarRemoto = ConversorRemoto.lerLugar(dados);
            if (local == null) {
                if (remoto.porLocal()) {
                    if (lugarRemoto == null) {
                        continue;
                    }
                    remoto.lugarId = lugarNaRoom(context, lugarRemoto);
                }
                remoto.id = dao.inserir(remoto);
                Agendador.atualizar(context, remoto);
            } else if (remoto.atualizadoEm > local.atualizadoEm) {
                Long lugarAnterior = local.lugarId;
                ConversorRemoto.copiarParaLembrete(dados, documento.getId(), local);
                if (local.porLocal()) {
                    // O cuidador pode ter escolhido outro sítio no mapa; senão fica o lugar que já tinha
                    local.lugarId = lugarRemoto != null ? Long.valueOf(lugarNaRoom(context, lugarRemoto)) : lugarAnterior;
                    if (local.lugarId == null) {
                        continue;
                    }
                } else {
                    local.lugarId = null;
                }
                dao.atualizar(local);
                Agendador.atualizar(context, local);
            }
        }
    }

    @WorkerThread
    private static Lugar lugarDoLembrete(Context context, Lembrete lembrete) {
        if (lembrete.lugarId == null) {
            return null;
        }
        return BaseDados.obter(context).lugarDao().obterPorIdSync(lembrete.lugarId);
    }

    /**
     * Devolve o id do lugar escolhido pelo cuidador, reutilizando um lugar igual que o paciente já
     * tenha (mesmo nome e ponto) ou criando-o. Se o nome já existir noutro sítio, junta "(2)", "(3)"...
     */
    @WorkerThread
    private static long lugarNaRoom(Context context, Lugar escolhido) {
        LugarDao lugares = BaseDados.obter(context).lugarDao();
        for (Lugar existente : lugares.obterTodosSync()) {
            if (ConversorRemoto.mesmoLugar(existente, escolhido)) {
                return existente.id;
            }
        }
        String nomeBase = escolhido.nome;
        for (int n = 2; lugares.contarComNomeSync(escolhido.nome, 0) > 0; n++) {
            escolhido.nome = nomeBase + " (" + n + ")";
        }
        escolhido.criadoEm = System.currentTimeMillis();
        return lugares.inserir(escolhido);
    }
}
