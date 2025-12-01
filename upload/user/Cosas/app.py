from datetime import datetime
import json
import os
import flet
from flet import (
    Page, Row, Column, Card, Container, Text, TextField, Dropdown,
    DropdownOption, ElevatedButton, Icon, Icons, DataTable, DataRow,
    DataCell, DataColumn, SnackBar, Colors, Checkbox
)

DATA_FILE = "vehiculos.json"
LOG_FILE = "registro_accesos.json"

def load_data():
    if os.path.exists(DATA_FILE):
        try:
            return json.load(open(DATA_FILE, "r", encoding="utf-8"))
        except:
            return []
    return []


def save_data(vehiculos):
    json.dump(vehiculos, open(DATA_FILE, "w+", encoding="utf-8"), indent=2, ensure_ascii=False)


def load_log():
    if os.path.exists(LOG_FILE):
        try:
            return json.load(open(LOG_FILE, "r", encoding="utf-8"))
        except:
            return []
    return []


def save_log(registro):
    json.dump(registro, open(LOG_FILE, "w+", encoding="utf-8"), indent=2, ensure_ascii=False)

def main(page: Page):

    page.title = "Sistema de Control de Acceso de Vehículos"
    page.window_width = 1100
    page.window_height = 700
    page.padding = 20

    vehiculos = load_data()
    registro = load_log()

    tf_matricula = TextField(label="Matrícula", width=250, hint_text="Ej: 8029PEP")
    tf_propietario = TextField(label="Propietario", width=250)
    dd_tipo = Dropdown(
        label="Tipo de vehículo",
        width=250,
        options=[
            DropdownOption("Coche"),
            DropdownOption("Moto"),
            DropdownOption("Camión"),
            DropdownOption("Autocaravana"),
            DropdownOption("Bici eléctrica")
        ],
        value="Coche"
    )

    tf_check = TextField(label="Introduce matrícula", width=300, hint_text="Ej: 8029PEP")
    lbl_result = Text("")

    data_table = DataTable(
        columns=[
            DataColumn(Text("Fecha/Hora")),
            DataColumn(Text("Matrícula")),
            DataColumn(Text("Resultado"))
        ],
        rows=[]
    )

    def refresh_table():
        data_table.rows.clear()
        for item in sorted(registro, key=lambda x: x["fecha"], reverse=True):
            ic = "✔ Permitido" if item["resultado"] == "Permitido" else "✘ Denegado"
            data_table.rows.append(
                DataRow(cells=[
                    DataCell(Text(item["fecha"])),
                    DataCell(Text(item["matricula"])),
                    DataCell(Text(ic))
                ])
            )
        page.update()

    refresh_table()

    def on_add_click(e):
        m = tf_matricula.value.strip().upper()
        p = tf_propietario.value.strip()
        t = dd_tipo.value

        if not m:
            page.snack_bar = SnackBar(Text("La matrícula es obligatoria."))
            page.snack_bar.open = True
            page.update()
            return

        if any(v["matricula"] == m for v in vehiculos):
            page.snack_bar = SnackBar(Text("Esa matrícula ya está registrada."))
            page.snack_bar.open = True
            page.update()
            return

        vehiculos.append({"matricula": m, "propietario": p, "tipo": t})
        save_data(vehiculos)

        tf_matricula.value = ""
        tf_propietario.value = ""
        dd_tipo.value = "Coche"

        page.snack_bar = SnackBar(Text(f"Vehículo {m} añadido correctamente."))
        page.snack_bar.open = True
        page.update()

    def on_check_click(e):
        m = tf_check.value.strip().upper()
        if not m:
            return

        permitido = any(v["matricula"] == m for v in vehiculos)
        resultado = "Permitido" if permitido else "Denegado"

        lbl_result.value = f"Acceso {resultado.lower()} a {m}"
        lbl_result.color = Colors.GREEN if permitido else Colors.RED

        registro.append({
            "fecha": datetime.now().strftime("%Y-%m-%d %H:%M:%S"),
            "matricula": m,
            "resultado": resultado
        })
        save_log(registro)

        tf_check.value = ""
        refresh_table()
        page.update()

    confirm_delete = Checkbox(label="Confirmar para borrar")

    def clear_data(e):
        if not confirm_delete.value:
            page.snack_bar = SnackBar(Text("Activa la casilla para confirmar."))
            page.snack_bar.open = True
            page.update()
            return

        vehiculos.clear()
        registro.clear()
        save_data(vehiculos)
        save_log(registro)
        lbl_result.value = ""
        refresh_table()

        page.snack_bar = SnackBar(Text("Datos eliminados."))
        page.snack_bar.open = True
        page.update()


    card_registro = Card(
        content=Container(
            padding=20,
            content=Column([
                Text("Registro de vehículos autorizados", size=18, weight="bold"),
                tf_matricula,
                tf_propietario,
                dd_tipo,
                ElevatedButton("Añadir vehículo", on_click=on_add_click)
            ])
        ),
        width=400
    )

    card_control = Card(
        content=Container(
            padding=20,
            content=Column([
                Text("Control de acceso", size=18, weight="bold"),
                tf_check,
                ElevatedButton("Comprobar acceso", on_click=on_check_click),
                lbl_result,
                confirm_delete,
                ElevatedButton("Borrar todo", on_click=clear_data, bgcolor=Colors.RED_200),
            ])
        ),
        width=350
    )

    page.add(
        Row([card_registro, card_control]),
        Container(height=20),
        Text("Registro de accesos", size=18, weight="bold"),
        data_table
    )

if __name__ == "__main__":
    flet.app(target=main)
