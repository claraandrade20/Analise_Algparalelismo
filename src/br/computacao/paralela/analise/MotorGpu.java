package br.computacao.paralela.analise;

import org.jocl.CL;
import org.jocl.Pointer;
import org.jocl.Sizeof;
import org.jocl.cl_command_queue;
import org.jocl.cl_context;
import org.jocl.cl_context_properties;
import org.jocl.cl_device_id;
import org.jocl.cl_kernel;
import org.jocl.cl_mem;
import org.jocl.cl_platform_id;
import org.jocl.cl_program;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.jocl.CL.CL_CONTEXT_PLATFORM;
import static org.jocl.CL.CL_DEVICE_LOCAL_MEM_SIZE;
import static org.jocl.CL.CL_DEVICE_MAX_COMPUTE_UNITS;
import static org.jocl.CL.CL_DEVICE_MAX_MEM_ALLOC_SIZE;
import static org.jocl.CL.CL_DEVICE_MAX_WORK_GROUP_SIZE;
import static org.jocl.CL.CL_DEVICE_NAME;
import static org.jocl.CL.CL_DEVICE_TYPE_CPU;
import static org.jocl.CL.CL_DEVICE_TYPE_GPU;
import static org.jocl.CL.CL_DEVICE_VENDOR;
import static org.jocl.CL.CL_MEM_COPY_HOST_PTR;
import static org.jocl.CL.CL_MEM_READ_ONLY;
import static org.jocl.CL.CL_MEM_WRITE_ONLY;
import static org.jocl.CL.CL_PROGRAM_BUILD_LOG;
import static org.jocl.CL.CL_SUCCESS;
import static org.jocl.CL.clBuildProgram;
import static org.jocl.CL.clCreateBuffer;
import static org.jocl.CL.clCreateCommandQueueWithProperties;
import static org.jocl.CL.clCreateContext;
import static org.jocl.CL.clCreateKernel;
import static org.jocl.CL.clCreateProgramWithSource;
import static org.jocl.CL.clEnqueueNDRangeKernel;
import static org.jocl.CL.clEnqueueReadBuffer;
import static org.jocl.CL.clGetDeviceIDs;
import static org.jocl.CL.clGetDeviceInfo;
import static org.jocl.CL.clGetPlatformIDs;
import static org.jocl.CL.clGetProgramBuildInfo;
import static org.jocl.CL.clReleaseCommandQueue;
import static org.jocl.CL.clReleaseContext;
import static org.jocl.CL.clReleaseKernel;
import static org.jocl.CL.clReleaseMemObject;
import static org.jocl.CL.clReleaseProgram;
import static org.jocl.CL.clSetKernelArg;

/**
 * Contagem na GPU com JOCL 2.0.4. O contexto e o kernel são criados uma vez;
 * cada medição inclui a cópia do texto, a execução e a leitura do resultado.
 */
public final class MotorGpu implements AutoCloseable {

    private static MotorGpu instancia;

    private final cl_context contexto;
    private final cl_command_queue fila;
    private final cl_program programa;
    private final cl_kernel kernel;
    private final cl_device_id dispositivo;
    private final String nomeDispositivo;
    private final String fornecedor;
    private final int unidadesComputacao;
    private final long memoriaLocal;
    private final long maxWorkGroup;
    private final long maxAlocacao;
    private final boolean gpuDeVerdade;
    private final int workgroupPadrao;
    private final List<Integer> workgroups;

    /** Usado só na verificação, para forçar a divisão do texto em pedaços. 0 desliga. */
    long limiteChunkForcado;

    private MotorGpu(cl_context contexto, cl_command_queue fila, cl_program programa, cl_kernel kernel,
                     cl_device_id dispositivo, String nomeDispositivo, String fornecedor,
                     int unidadesComputacao, long memoriaLocal, long maxWorkGroup,
                     long maxAlocacao, boolean gpuDeVerdade,
                     int workgroupPadrao, List<Integer> workgroups) {
        this.contexto = contexto;
        this.fila = fila;
        this.programa = programa;
        this.kernel = kernel;
        this.dispositivo = dispositivo;
        this.nomeDispositivo = nomeDispositivo;
        this.fornecedor = fornecedor;
        this.unidadesComputacao = unidadesComputacao;
        this.memoriaLocal = memoriaLocal;
        this.maxWorkGroup = maxWorkGroup;
        this.maxAlocacao = maxAlocacao;
        this.gpuDeVerdade = gpuDeVerdade;
        this.workgroupPadrao = workgroupPadrao;
        this.workgroups = workgroups;
    }

    public static synchronized MotorGpu obter() {
        if (instancia == null) {
            instancia = iniciar();
        }
        return instancia;
    }

    public static synchronized void encerrar() {
        if (instancia != null) {
            instancia.close();
            instancia = null;
        }
    }

    public String nomeDispositivo() {
        return nomeDispositivo;
    }

    public String fornecedor() {
        return fornecedor;
    }

    public int unidadesComputacao() {
        return unidadesComputacao;
    }

    public boolean gpuDeVerdade() {
        return gpuDeVerdade;
    }

    public int workgroupPadrao() {
        return workgroupPadrao;
    }

    public List<Integer> workgroupsDisponiveis() {
        return workgroups;
    }

    public long maxAlocacao() {
        return maxAlocacao;
    }

    public String descricao() {
        String tipo = gpuDeVerdade ? "GPU" : "CPU via OpenCL (não havia GPU)";
        return tipo + ": " + nomeDispositivo
                + " (" + fornecedor + "), unidades de computação=" + unidadesComputacao
                + ", grupo máximo=" + maxWorkGroup
                + ", grupo usado=" + workgroupPadrao
                + ", memória local=" + memoriaLocal + " bytes"
                + ", alocação máxima=" + maxAlocacao + " bytes";
    }

    public Resultado contar(String texto, String palavra, int workgroup) {
        if (workgroup < 1 || (workgroup & (workgroup - 1)) != 0) {
            throw new IllegalArgumentException("O grupo de trabalho precisa ser potência de 2: " + workgroup);
        }
        if (workgroup > maxWorkGroup) {
            throw new IllegalArgumentException("Grupo " + workgroup + " maior que o máximo do dispositivo (" + maxWorkGroup + ").");
        }
        long inicio = System.nanoTime();
        int[] codigos = RegrasTexto.codigos(texto);
        int[] alvo = RegrasTexto.codigosPalavra(palavra);
        long ocorrencias = contarCodigos(codigos, alvo, workgroup);
        long fim = System.nanoTime();
        String rotulo = (gpuDeVerdade ? "GPU" : "OpenCL-CPU") + " " + nomeDispositivo + " wg=" + workgroup;
        return new Resultado("ParallelGPU", ocorrencias, fim - inicio, workgroup, rotulo);
    }

    private long contarCodigos(int[] codigos, int[] alvo, int workgroup) {
        if (codigos.length == 0) {
            return 0;
        }
        long limite = limiteChunkForcado > 0 ? limiteChunkForcado : limiteChunk(workgroup);
        long total = 0;
        int pos = 0;
        int n = codigos.length;
        while (pos < n) {
            int fim = pos + (int) Math.min(limite, (long) n - pos);
            if (fim < n && RegrasTexto.ehPalavra(codigos[fim - 1]) && RegrasTexto.ehPalavra(codigos[fim])) {
                int recuo = fim;
                while (recuo > pos && RegrasTexto.ehPalavra(codigos[recuo - 1])) {
                    recuo--;
                }
                if (recuo > pos) {
                    fim = recuo;
                }
            }
            if (fim <= pos) {
                fim = pos + 1;
                while (fim < n && RegrasTexto.ehPalavra(codigos[fim])) {
                    fim++;
                }
            }
            int[] fatia = (pos == 0 && fim == n) ? codigos : Arrays.copyOfRange(codigos, pos, fim);
            total += executarKernel(fatia, alvo, workgroup);
            pos = fim;
        }
        return total;
    }

    /**
     * O texto só é fatiado se não couber em uma alocação do dispositivo.
     * CL_DEVICE_MAX_WORK_ITEM_SIZES limita o grupo local, não a grade global,
     * e não pode ser usado como tamanho de cada kernel.
     */
    private long limiteChunk(int workgroup) {
        long porMemoria = (long) (maxAlocacao * 0.60 / Sizeof.cl_int);
        return Math.max(workgroup, porMemoria);
    }

    private long executarKernel(int[] texto, int[] alvo, int workgroup) {
        int n = texto.length;
        int m = alvo.length;
        long global = ((n + (long) workgroup - 1) / workgroup) * workgroup;
        int grupos = (int) (global / workgroup);

        cl_mem memTexto = null;
        cl_mem memAlvo = null;
        cl_mem memParciais = null;
        try {
            memTexto = clCreateBuffer(contexto, CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR,
                    (long) Sizeof.cl_int * n, Pointer.to(texto), null);
            memAlvo = clCreateBuffer(contexto, CL_MEM_READ_ONLY | CL_MEM_COPY_HOST_PTR,
                    (long) Sizeof.cl_int * m, Pointer.to(alvo), null);
            memParciais = clCreateBuffer(contexto, CL_MEM_WRITE_ONLY,
                    (long) Sizeof.cl_int * grupos, null, null);

            clSetKernelArg(kernel, 0, Sizeof.cl_mem, Pointer.to(memTexto));
            clSetKernelArg(kernel, 1, Sizeof.cl_int, Pointer.to(new int[]{n}));
            clSetKernelArg(kernel, 2, Sizeof.cl_mem, Pointer.to(memAlvo));
            clSetKernelArg(kernel, 3, Sizeof.cl_int, Pointer.to(new int[]{m}));
            clSetKernelArg(kernel, 4, Sizeof.cl_mem, Pointer.to(memParciais));
            clSetKernelArg(kernel, 5, (long) workgroup * Sizeof.cl_int, null);

            clEnqueueNDRangeKernel(fila, kernel, 1, null,
                    new long[]{global}, new long[]{workgroup}, 0, null, null);

            int[] parciais = new int[grupos];
            clEnqueueReadBuffer(fila, memParciais, true, 0,
                    (long) Sizeof.cl_int * grupos, Pointer.to(parciais), 0, null, null);

            long soma = 0;
            for (int valor : parciais) {
                soma += valor;
            }
            return soma;
        } finally {
            liberar(memTexto);
            liberar(memAlvo);
            liberar(memParciais);
        }
    }

    private static void liberar(cl_mem memoria) {
        if (memoria != null) {
            clReleaseMemObject(memoria);
        }
    }

    private static MotorGpu iniciar() {
        try {
            CL.setExceptionsEnabled(true);
        } catch (UnsatisfiedLinkError e) {
            throw new IllegalStateException(
                    "Não foi possível carregar a JOCL. Confira se lib/jocl-2.0.4.jar está no classpath.", e);
        }

        int[] nPlataformas = new int[1];
        clGetPlatformIDs(0, null, nPlataformas);
        if (nPlataformas[0] == 0) {
            throw new IllegalStateException(
                    "Nenhuma plataforma OpenCL foi encontrada. O driver da placa de vídeo precisa expor OpenCL "
                            + "(no Windows, C:\\Windows\\System32\\OpenCL.dll).");
        }
        cl_platform_id[] plataformas = new cl_platform_id[nPlataformas[0]];
        clGetPlatformIDs(plataformas.length, plataformas, null);

        cl_device_id escolhido = null;
        cl_platform_id plataformaEscolhida = null;
        boolean ehGpu = false;
        for (cl_platform_id plataforma : plataformas) {
            cl_device_id gpu = primeiroDispositivo(plataforma, CL_DEVICE_TYPE_GPU);
            if (gpu != null) {
                escolhido = gpu;
                plataformaEscolhida = plataforma;
                ehGpu = true;
                break;
            }
        }
        if (escolhido == null) {
            for (cl_platform_id plataforma : plataformas) {
                cl_device_id cpu = primeiroDispositivo(plataforma, CL_DEVICE_TYPE_CPU);
                if (cpu != null) {
                    escolhido = cpu;
                    plataformaEscolhida = plataforma;
                    break;
                }
            }
        }
        if (escolhido == null) {
            throw new IllegalStateException("A plataforma OpenCL existe, mas não há dispositivo de GPU nem de CPU.");
        }

        String nome = infoTexto(escolhido, CL_DEVICE_NAME);
        String fornecedor = infoTexto(escolhido, CL_DEVICE_VENDOR);
        int unidades = (int) infoInteiro(escolhido, CL_DEVICE_MAX_COMPUTE_UNITS);
        long memLocal = infoInteiro(escolhido, CL_DEVICE_LOCAL_MEM_SIZE);
        long maxGrupo = infoInteiro(escolhido, CL_DEVICE_MAX_WORK_GROUP_SIZE);
        long maxAloc = infoInteiro(escolhido, CL_DEVICE_MAX_MEM_ALLOC_SIZE);

        List<Integer> grupos = new ArrayList<>();
        for (int candidato : new int[]{64, 128, 256}) {
            if (candidato <= maxGrupo && (long) candidato * Sizeof.cl_int <= memLocal) {
                grupos.add(candidato);
            }
        }
        if (grupos.isEmpty()) {
            int valor = 1;
            while ((long) valor * 2 <= maxGrupo && valor < 256 && (long) valor * 2 * Sizeof.cl_int <= memLocal) {
                valor *= 2;
            }
            grupos.add(valor);
        }
        int padrao = grupos.get(grupos.size() - 1);

        cl_context_properties propriedades = new cl_context_properties();
        propriedades.addProperty(CL_CONTEXT_PLATFORM, plataformaEscolhida);
        cl_context contexto = clCreateContext(propriedades, 1, new cl_device_id[]{escolhido}, null, null, null);
        cl_command_queue fila = clCreateCommandQueueWithProperties(contexto, escolhido, null, null);

        String fonte = lerKernel();
        cl_program programa = clCreateProgramWithSource(contexto, 1, new String[]{fonte}, null, null);
        try {
            clBuildProgram(programa, 1, new cl_device_id[]{escolhido}, "-cl-std=CL1.2", null, null);
        } catch (RuntimeException falha) {
            throw new IllegalStateException(
                    "Falha ao compilar o kernel OpenCL:\n" + logCompilacao(programa, escolhido), falha);
        }
        cl_kernel kernel = clCreateKernel(programa, "contar_palavras", null);

        System.out.println("OpenCL pronto: " + (ehGpu ? "GPU" : "CPU") + " " + nome
                + " | unidades=" + unidades + " | grupos=" + grupos
                + " | alocacaoMax=" + (maxAloc / (1024 * 1024)) + " MiB");
        return new MotorGpu(contexto, fila, programa, kernel, escolhido, nome, fornecedor, unidades,
                memLocal, maxGrupo, maxAloc, ehGpu, padrao, List.copyOf(grupos));
    }

    private static cl_device_id primeiroDispositivo(cl_platform_id plataforma, long tipo) {
        cl_device_id[] todos = listar(plataforma, tipo);
        if (todos == null || todos.length == 0) {
            return null;
        }
        return todos[0];
    }

    private static cl_device_id[] listar(cl_platform_id plataforma, long tipo) {
        int[] quantidade = new int[1];
        int codigo;
        try {
            codigo = clGetDeviceIDs(plataforma, tipo, 0, null, quantidade);
        } catch (RuntimeException e) {
            return null;
        }
        if (codigo != CL_SUCCESS || quantidade[0] == 0) {
            return null;
        }
        cl_device_id[] dispositivos = new cl_device_id[quantidade[0]];
        clGetDeviceIDs(plataforma, tipo, dispositivos.length, dispositivos, null);
        return dispositivos;
    }

    private static String lerKernel() {
        Path caminho = Path.of("opencl", "contar_palavras.cl");
        if (!Files.exists(caminho)) {
            throw new IllegalStateException(
                    "Kernel não encontrado em opencl/contar_palavras.cl. Execute o programa na pasta do projeto.");
        }
        try {
            return Files.readString(caminho, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler o kernel OpenCL.", e);
        }
    }

    private static String logCompilacao(cl_program programa, cl_device_id dispositivo) {
        long[] tamanho = new long[1];
        clGetProgramBuildInfo(programa, dispositivo, CL_PROGRAM_BUILD_LOG, 0, null, tamanho);
        byte[] buffer = new byte[(int) tamanho[0]];
        clGetProgramBuildInfo(programa, dispositivo, CL_PROGRAM_BUILD_LOG, buffer.length, Pointer.to(buffer), null);
        int fim = buffer.length;
        while (fim > 0 && buffer[fim - 1] == 0) {
            fim--;
        }
        return new String(buffer, 0, fim, StandardCharsets.UTF_8);
    }

    private static String infoTexto(cl_device_id dispositivo, int parametro) {
        long[] tamanho = new long[1];
        clGetDeviceInfo(dispositivo, parametro, 0, null, tamanho);
        byte[] buffer = new byte[(int) tamanho[0]];
        clGetDeviceInfo(dispositivo, parametro, buffer.length, Pointer.to(buffer), null);
        int fim = buffer.length;
        while (fim > 0 && buffer[fim - 1] == 0) {
            fim--;
        }
        return new String(buffer, 0, fim, StandardCharsets.UTF_8).trim();
    }

    private static long infoInteiro(cl_device_id dispositivo, int parametro) {
        long[] tamanho = new long[1];
        clGetDeviceInfo(dispositivo, parametro, 0, null, tamanho);
        int n = (int) tamanho[0];
        byte[] bruto = new byte[n];
        clGetDeviceInfo(dispositivo, parametro, n, Pointer.to(bruto), null);
        long valor = 0;
        int bytes = Math.min(n, 8);
        for (int i = 0; i < bytes; i++) {
            valor |= (bruto[i] & 0xFFL) << (8 * i);
        }
        return valor;
    }

    @Override
    public void close() {
        clReleaseKernel(kernel);
        clReleaseProgram(programa);
        clReleaseCommandQueue(fila);
        clReleaseContext(contexto);
    }
}
