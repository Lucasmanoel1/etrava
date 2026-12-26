// O executável da área de trabalho (D-232). Não leva o jogo dentro: compila o que mudou no projeto e abre.
// Se o código estiver quebrado, abre a última versão que compilou. Gerado por tools/atalho/criar.ps1.
using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Text;
using System.Threading;
using System.Windows.Forms;

static class Atalho {
    const string Raiz = @"@RAIZ@";
    static readonly string Install = Path.Combine(Raiz, @"game-client\build\install");
    static readonly string Log = Path.Combine(Path.GetTempPath(), "divida-de-sal-atalho.log");

    [STAThread]
    static void Main() {
        bool novo;
        using (new Mutex(true, "DividaDeSalAtalho", out novo)) {
            if (!novo) return; // clique duplo repetido
            if (!File.Exists(Path.Combine(Raiz, "gradlew.bat"))) {
                Erro("Não achei o projeto em " + Raiz + ".\nSe a pasta mudou de lugar, rode tools\\atalho\\criar.ps1 nela.");
                return;
            }
            bool compilou = false;
            Form f = Janela();
            f.Shown += delegate {
                var t = new Thread(delegate() { compilou = Compilar(); f.BeginInvoke((Action)f.Close); });
                t.IsBackground = true;
                t.Start();
            };
            Application.Run(f);
            string nota = Path.Combine(Install, "java.txt"), lib = Path.Combine(Install, @"game-client\lib");
            if (!File.Exists(nota) || !Directory.Exists(lib)) {
                Erro("O jogo não compilou. Detalhes em " + Log);
                return;
            }
            if (!compilou)
                MessageBox.Show("A versão mais nova não compilou. Vou abrir a última que funcionou.\nDetalhes em " + Log,
                    "Dívida de Sal", MessageBoxButtons.OK, MessageBoxIcon.Warning);
            var p = new ProcessStartInfo(Path.Combine(File.ReadAllText(nota).Trim(), @"bin\javaw.exe"),
                "-Xmx1g \"-Detrava.home=" + Raiz + "\" -cp \"" + lib + "\\*\" etrava.client.Lwjgl3Launcher");
            p.WorkingDirectory = Raiz;
            p.UseShellExecute = false;
            Process.Start(p);
        }
    }

    static bool Compilar() {
        try {
            var p = new ProcessStartInfo("cmd.exe", "/c \"\"" + Path.Combine(Raiz, "gradlew.bat") + "\" :game-client:prepararJogo -q --console=plain > \"" + Log + "\" 2>&1\"");
            p.WorkingDirectory = Raiz;
            p.UseShellExecute = false;
            p.CreateNoWindow = true;
            using (var x = Process.Start(p)) {
                if (!x.WaitForExit(300000)) { x.Kill(); return false; }
                return x.ExitCode == 0;
            }
        } catch (Exception e) {
            File.WriteAllText(Log, e.ToString(), Encoding.UTF8);
            return false;
        }
    }

    static Form Janela() {
        var f = new Form();
        f.FormBorderStyle = FormBorderStyle.None;
        f.StartPosition = FormStartPosition.CenterScreen;
        f.Size = new Size(360, 90);
        f.BackColor = Color.FromArgb(28, 22, 19);
        f.Text = "Dívida de Sal";
        f.Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath);
        var l = new Label();
        l.Dock = DockStyle.Fill;
        l.TextAlign = ContentAlignment.MiddleCenter;
        l.ForeColor = Color.FromArgb(232, 220, 196);
        l.Font = new Font("Georgia", 12f);
        l.Text = "Preparando a versão mais nova…";
        f.Controls.Add(l);
        return f;
    }

    static void Erro(string m) { MessageBox.Show(m, "Dívida de Sal", MessageBoxButtons.OK, MessageBoxIcon.Error); }
}
