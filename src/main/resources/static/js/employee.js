// ===== Справочники с кнопкой «Добавить» =====
(function ($) {
    var CODE_NAME = [
        {param: "code", label: "Код", max: 10, required: true},
        {param: "name", label: "Название", max: 255, required: true}
    ];
    var dictionaries = {
        university: {url: "/education/universities", select: ".university-select", title: "Новый университет", fields: CODE_NAME},
        speciality: {url: "/education/speciality", select: ".speciality-select", title: "Новая специальность", fields: CODE_NAME},
        specialization: {url: "/development/specializations", select: ".specialization-select", title: "Новое направление", fields: CODE_NAME},
        role: {url: "/development/roles", select: ".role-select", title: "Новая роль", fields: CODE_NAME},
        skill: {
            url: "/development/skills", select: ".skills-select", title: "Новый навык", fields: CODE_NAME, multi: true,
            bulkTitle: "Добавить несколько навыков"
        },
        organisation: {
            url: "/organisations", select: ".organisation-select", title: "Новая организация",
            fields: [
                {param: "name", label: "Название", max: 255, required: true},
                {param: "description", label: "Описание", max: 1000, required: false}
            ]
        }
    };
    var optionsCache = {};   // key -> актуальный список после первого обновления
    var currentDict = null;  // справочник, для которого открыт диалог
    var $dictTarget = null;  // селект, из которого открыли диалог

    var skillsMultiselect = {
        columns: 1,
        search: true,
        selectAll: true,
        texts: {placeholder: 'Навыки', search: 'Навыки'}
    };

    // pick = {$el, id, exact}: селект, в котором нужно выбрать только что созданную запись (id)
    // или точный набор записей (exact: массив id, прежний выбор отбрасывается)
    function fillOptions($selects, items, multi, pick) {
        $selects.each(function () {
            var $s = $(this);
            var current = $s.val();
            if (multi) {
                current = current || [];
            }
            if (pick && pick.$el && pick.$el[0] === this) {
                if (pick.exact) {
                    current = pick.exact.map(String);
                } else if (pick.id) {
                    current = multi ? current.concat(String(pick.id)) : String(pick.id);
                }
            }
            $s.empty();
            if (!multi) {
                $s.append($("<option>").val("").text("-- не выбрано --"));
            }
            $.each(items, function (_, it) {
                $s.append($("<option>").val(it.id).text(it.name));
            });
            $s.val(current);
            if (multi && $s.data("ms-ready")) {
                $s.multiselect("reload"); // плагин перестраивает список по состоянию <select>
            }
        });
    }

    // новые строки/профили/проекты вызывают это, чтобы получить свежие списки
    window.applyDictionaryCache = function ($scope) {
        $.each(optionsCache, function (key, items) {
            fillOptions($scope.find(dictionaries[key].select), items, dictionaries[key].multi);
        });
    };

    // заполняет и инициализирует мультиселекты навыков в новой панели
    window.initSkillSelects = function ($scope) {
        $scope.find("select.skills-select").each(function () {
            var $s = $(this);
            if (optionsCache.skill) {
                fillOptions($s, optionsCache.skill, true);
            } else {
                $s.html($("#skill-options-template").html());
            }
            $s.multiselect(skillsMultiselect);
            $s.data("ms-ready", true);
        });
    };

    // exactNames: если передан, в целевом селекте выбираются ровно записи с этими названиями
    function reloadDictionary(key, newId, newName, exactNames) {
        var cfg = dictionaries[key];
        return $.ajax({url: cfg.url + "/values", dataType: "json", cache: false})
            .done(function (items) {
                optionsCache[key] = items;
                var id = newId;
                if (!id && newName) {
                    var found = items.filter(function (i) { return i.name === newName; })[0];
                    id = found && found.id;
                }
                var exact = null;
                if (exactNames && $dictTarget) {
                    var wanted = {};
                    exactNames.forEach(function (n) { wanted[n.toLowerCase()] = true; });
                    exact = items
                        .filter(function (i) { return wanted[$.trim(String(i.name)).toLowerCase()]; })
                        .map(function (i) { return i.id; });
                }
                fillOptions($(cfg.select), items, cfg.multi, {$el: $dictTarget, id: id, exact: exact});
            });
    }

    $(document).on("click", ".add-dictionary", function () {
        currentDict = $(this).data("dict");
        var cfg = dictionaries[currentDict];
        $dictTarget = $(this).closest(".with-button").find("select").first();
        var $dlg = $("#dictionary-dialog");
        $dlg.find(".dict-title").text(cfg.title);
        $.each(cfg.fields, function (i, f) {
            $dlg.find(".dict-l" + (i + 1)).text(f.label);
            $dlg.find(".dict-f" + (i + 1)).val("").attr("maxlength", f.max);
        });
        Fancybox.show([{src: "#dictionary-dialog", type: "inline"}]);
    });

    $(document).on("click", ".dict-cancel", function () {
        Fancybox.close();
    });

    $(document).on("click", ".dict-create", function () {
        var $dlg = $(this).closest(".dictionary-dialog");
        var key = currentDict;
        var cfg = dictionaries[key];
        var data = {};
        var valid = true;
        $.each(cfg.fields, function (i, f) {
            var v = $.trim($dlg.find(".dict-f" + (i + 1)).val());
            if (f.required && !v) {
                valid = false;
            }
            data[f.param] = v;
        });
        if (!valid) {
            alert("Заполните обязательные поля");
            return;
        }
        Fancybox.close();

        $.ajax({
            url: cfg.url + "/add",
            method: "POST",
            data: data,
            beforeSend: function (xhr) {
                xhr.setRequestHeader(csrfHeader, csrfToken); // объявлены в общем шаблоне
            }
        })
            .done(function (newId) {
                reloadDictionary(key, $.isNumeric(newId) ? newId : null, data.name);
            })
            .fail(function () { alert("Не удалось создать запись"); });
    });

    // ----- «Добавить несколько» -----
    // разбирает текст по запятым, точкам с запятой и переводам строк, убирает пустые и дубли
    function parseNames(text) {
        var seen = {}, out = [];
        text.split(/[,;\r\n]+/).forEach(function (s) {
            var n = $.trim(s), k = n.toLowerCase();
            if (n && !seen[k]) {
                seen[k] = true;
                out.push(n);
            }
        });
        return out;
    }

    $(document).on("click", ".add-dictionary-bulk", function () {
        currentDict = $(this).data("dict");
        $dictTarget = $(this).closest(".with-button").find("select").first();
        var selected = $dictTarget.find("option:selected").map(function () {
            return $.trim($(this).text());
        }).get();
        $("#bulk-dialog .bulk-title").text(dictionaries[currentDict].bulkTitle);
        $("#bulk-dialog .bulk-text").val(selected.join(", "));
        Fancybox.show([{src: "#bulk-dialog", type: "inline"}]);
    });

    $(document).on("click", ".bulk-cancel", function () {
        Fancybox.close();
    });

    $(document).on("click", ".bulk-ok", function () {
        var names = parseNames($("#bulk-dialog .bulk-text").val());
        var key = currentDict;
        Fancybox.close();

        if (!names.length) { // поле очистили: просто снимаем выбор, на сервер ничего не шлём
            $dictTarget.val([]).multiselect("reload");
            return;
        }
        $.ajax({
            url: dictionaries[key].url + "/add/values",
            method: "POST",
            data: {values: names.join(",")},
            beforeSend: function (xhr) {
                xhr.setRequestHeader(csrfHeader, csrfToken);
            }
        })
            .done(function () { reloadDictionary(key, null, null, names); })
            .fail(function () { alert("Не удалось добавить значения"); });
    });
})(jQuery);

// ===== Профили и проекты =====
jQuery(function ($) {
    var api = (window.employeeForm = window.employeeForm || {});
    var $profileTabs = $("#profile-tabs").tabs();
    var profileTpl = $("#profile-template").html();
    var projectTpl = $("#project-template").html();
    var profileCounter = 0;

    function addProject($profilePanel) {
        var p = $profilePanel.data("index");
        var r = $profilePanel.data("nextProject");
        $profilePanel.data("nextProject", r + 1);

        var id = "project-" + p + "-" + r;
        var $tabs = $profilePanel.find(".projects-tabs");

        $tabs.children("ul").append(
            '<li><a href="#' + id + '" data-default="Проект ' + (r + 1) + '">Проект ' + (r + 1) + '</a></li>'
        );
        $tabs.append(
            '<div class="project-panel" id="' + id + '">'
            + projectTpl.replace(/__P__/g, p).replace(/__R__/g, r)
            + '</div>'
        );

        if ($tabs.hasClass("ui-tabs")) {
            $tabs.tabs("refresh");
        } else {
            $tabs.tabs().addClass("ui-tabs-vertical ui-helper-clearfix");
        }
        $tabs.find("li").removeClass("ui-corner-top").addClass("ui-corner-left");
        $tabs.tabs("option", "active", $tabs.children("ul").children().length - 1);

        // после активации вкладки, чтобы панель была видима
        var $panelNew = $("#" + id);
        $panelNew.find("select.organisation-select").html($("#organisation-options-template").html());
        $panelNew.find("select.role-select").html($("#role-options-template").html());
        applyDictionaryCache($panelNew); // если списки уже обновляли, берём свежие
        initSkillSelects($panelNew);
    }

    function addProfile() {
        var p = profileCounter++;
        var id = "profile-tab-" + p;

        $profileTabs.children("ul").append(
            '<li><a href="#' + id + '" data-default="Профиль ' + (p + 1) + '">Профиль ' + (p + 1) + '</a></li>'
        );
        var $panel = $('<div class="profile-panel" id="' + id + '"></div>')
            .html(profileTpl.replace(/__P__/g, p))
            .data("index", p)
            .data("nextProject", 0);
        $profileTabs.append($panel);
        $profileTabs.tabs("refresh");
        $profileTabs.tabs("option", "active", $profileTabs.children("ul").children().length - 1);

        var $grades = $panel.find("select.grades-select");
        $grades.html($("#grade-options-template").html()).multiselect({
            columns: 1,
            search: true,
            selectAll: true,
            texts: {
                placeholder: 'Грейды',
                search: 'Грейды'
            }
        });

        var $spec = $panel.find("select.specialization-select");
        $spec.html($("#specialization-options-template").html());
        applyDictionaryCache($panel); // если списки уже обновляли, берём свежие

        // навыки профиля; область сужена до шапки, чтобы не задеть селекты проектов
        initSkillSelects($panel.children(".profile-head"));

        addProject($panel); // по умолчанию один проект
    }

    api.addProfile = addProfile;
    api.addProject = addProject;

    // подпись вкладки = введённое название (или "Профиль N"/"Проект N" по умолчанию)
    $(document).on("input", "[data-tab-title]", function () {
        var panelId = $(this).closest(".ui-tabs-panel").attr("id");
        var $a = $('a[href="#' + panelId + '"]');
        $a.text($.trim($(this).val()) || $a.data("default"));
    });

    $("#add-profile").on("click", addProfile);

    $(document).on("click", ".add-project", function () {
        addProject($(this).closest(".profile-panel"));
    });

    addProfile(); // по умолчанию один профиль
});

// ===== Государство -> города =====
jQuery(function ($) {
    var api = (window.employeeForm = window.employeeForm || {});
    var $state = $("#stateId");
    var $city = $("#cityId");
    var seq = 0; // номер последнего запроса: ответы устаревших запросов игнорируются

    function loadCities(selectedId) {
        var my = ++seq;
        var stateId = $state.val();
        $city.empty().append('<option value="">-- не выбрано --</option>');

        if (!stateId) {
            $city.prop("disabled", true);
            return;
        }
        $.getJSON($city.data("url"), {stateId: stateId})
            .done(function (items) {
                if (my !== seq) {
                    return;
                }
                $.each(items, function (_, it) {
                    $city.append($("<option>").val(it.id).text(it.name));
                });
                if (selectedId) {
                    $city.val(selectedId);
                }
            })
            .always(function () {
                if (my === seq) {
                    $city.prop("disabled", false);
                }
            });
    }

    api.loadCities = loadCities;

    $state.on("change", function () {
        loadCities();
    });

    loadCities($city.data("selected")); // для формы редактирования
});

// ===== Правые вкладки и языки =====
jQuery(function ($) {
    var api = (window.employeeForm = window.employeeForm || {});
    $("#right-tabs").tabs();

    var languageTpl = $("#language-template").html();

    function reindexLanguages() {
        $("#languages-body tr").each(function (i) {
            $(this).find("[name]").each(function () {
                this.name = this.name.replace(/languages\[\d+\]/, "languages[" + i + "]");
            });
        });
    }

    function addLanguage(languageId, level) {
        var next = $("#languages-body tr").length;
        var $row = $(languageTpl.replace(/__L__/g, next));
        if (languageId) {
            $row.find("select[name$='.languageId']").val(languageId);
        }
        if (level) {
            $row.find("select[name$='.level']").val(level);
        }
        $("#languages-body").append($row);
    }

    api.addLanguage = addLanguage;

    $("#add-language").on("click", function () {
        addLanguage(); // новые строки по кнопке остаются пустыми
    });

    $(document).on("click", ".remove-language", function () {
        $(this).closest("tr").remove();
        reindexLanguages(); // чтобы в списке не было дыр (null-элементов)
    });

    // по умолчанию: русский (id приходит с сервера), родной
    addLanguage($("#tab-languages").data("defaultLanguageId"), "NATIVE");
});

// ===== Образование =====
jQuery(function ($) {
    var api = (window.employeeForm = window.employeeForm || {});
    var educationTpl = $("#education-template").html();

    function addEducation() {
        var next = $("#education-table .education-item").length;
        var $item = $(educationTpl.replace(/__E__/g, next).trim());
        $("#education-table").append($item);
        applyDictionaryCache($item);
    }

    function reindexEducations() {
        $("#education-table .education-item").each(function (i) {
            $(this).find("[name]").each(function () {
                this.name = this.name.replace(/educations\[\d+\]/, "educations[" + i + "]");
            });
        });
    }

    api.addEducation = addEducation;

    $("#add-education").on("click", addEducation);

    $(document).on("click", ".remove-education", function () {
        $(this).closest(".education-item").remove();
        reindexEducations();
    });
});

// ===== Сохранение формы и восстановление (режим debug: переживает перезапуск) =====
// Должен идти последним: использует функции, которые выставили блоки выше.
jQuery(function ($) {
    var api = window.employeeForm;
    var KEY = "employeeFormDraft";
    var DEBUG_KEY = "employeeFormDebug";
    var $form = $("form.edit-form");

    // страница редактирования: заполняем форму из сотрудника, черновик не трогаем
    if (window.employeeData) {
        restoreFromEmployee(window.employeeData);
        return;
    }

    // ?debug=1 включает режим, ?debug=clear стирает черновик, ?debug=0 выключает режим
    var debug = (function () {
        var m = /[?&]debug=(\w+)/.exec(location.search);
        try {
            if (m) {
                if (m[1] === "1") {
                    localStorage.setItem(DEBUG_KEY, "1");
                } else if (m[1] === "clear") {
                    sessionStorage.removeItem(KEY);
                } else {
                    localStorage.removeItem(DEBUG_KEY);
                    sessionStorage.removeItem(KEY);
                }
            }
            return localStorage.getItem(DEBUG_KEY) === "1";
        } catch (e) {
            return false;
        }
    })();

    function saveDraft() {
        try {
            var pairs = $form.serializeArray().filter(function (p) {
                return p.name.charAt(0) !== "_"; // служебные поля вроде _csrf не храним
            });
            sessionStorage.setItem(KEY, JSON.stringify(pairs));
        } catch (e) {
            // хранилище недоступно: просто не сможем восстановить
        }
    }

    // 1. Всегда сохраняем при отправке
    $form.on("submit", saveDraft);

    // в режиме debug ещё и при любом изменении полей
    if (debug) {
        var timer = null;
        $form.on("input change", function () {
            clearTimeout(timer);
            timer = setTimeout(saveDraft, 300);
        });
    }

    // 2. При загрузке страницы решаем, восстанавливать ли
    var raw = null;
    try {
        raw = sessionStorage.getItem(KEY);
        if (!debug) {
            sessionStorage.removeItem(KEY); // обычный режим: черновик живёт до первой загрузки
        }
    } catch (e) {
        return;
    }
    // обычный режим: только после ошибки (есть .alert-danger); debug: всегда, если есть черновик
    if (!raw || (!debug && !$(".alert-danger").length)) {
        return;
    }
    var pairs;
    try {
        pairs = JSON.parse(raw);
    } catch (e) {
        return;
    }
    restore(pairs);

    // превращает объект в пары name/value, такие же, как отдаёт serializeArray()
    function flatten(prefix, value, out) {
        if (value === null || value === undefined) {
            return;
        }
        if (Array.isArray(value)) {
            if (value.length && typeof value[0] === "object") {
                value.forEach(function (v, i) {
                    flatten(prefix + "[" + i + "]", v, out);
                });
            } else {
                value.forEach(function (v) {
                    out.push({name: prefix, value: String(v)}); // Set<Long> -> повторяющиеся ключи
                });
            }
        } else if (typeof value === "object") {
            $.each(value, function (k, v) {
                flatten(prefix ? prefix + "." + k : k, v, out);
            });
        } else {
            out.push({name: prefix, value: String(value)});
        }
    }

    function restoreFromEmployee(data) {
        // контакты: в форме по одному полю на тип, ищем по скрытому полю type
        $.each(data.contacts || [], function (_, c) {
            $form.find('input[type=hidden][name^="contacts["]').filter(function () {
                return this.value === c.type;
            }).siblings("input[type=text]").val(c.value);
        });

        // профили (с проектами), языки, образование
        var pairs = [];
        flatten("profiles", data.profiles, pairs);
        flatten("languages", data.languages, pairs);
        flatten("educations", data.educations, pairs);
        restore(pairs);
    }

    function restore(pairs) {
        // сколько профилей, проектов, языков и образований было в форме
        var maxProfile = 0, maxProject = {}, maxLang = -1, maxEdu = -1;
        var byName = {};
        pairs.forEach(function (p) {
            (byName[p.name] = byName[p.name] || []).push(p.value);
            var m;
            if ((m = /^profiles\[(\d+)\]\.projects\[(\d+)\]/.exec(p.name))) {
                maxProject[m[1]] = Math.max(maxProject[m[1]] || 0, +m[2]);
            }
            if ((m = /^profiles\[(\d+)\]/.exec(p.name))) {
                maxProfile = Math.max(maxProfile, +m[1]);
            }
            if ((m = /^languages\[(\d+)\]/.exec(p.name))) {
                maxLang = Math.max(maxLang, +m[1]);
            }
            if ((m = /^educations\[(\d+)\]/.exec(p.name))) {
                maxEdu = Math.max(maxEdu, +m[1]);
            }
        });

        // достраиваем структуру: профиль 0 и его проект 0 уже есть
        for (var p = 0; p <= maxProfile; p++) {
            if (p > 0) {
                api.addProfile();
            }
            for (var r = 1; r <= (maxProject[p] || 0); r++) {
                api.addProject($("#profile-tab-" + p));
            }
        }
        $("#languages-body").empty(); // убираем строку по умолчанию
        for (var l = 0; l <= maxLang; l++) {
            api.addLanguage();
        }
        for (var e = 0; e <= maxEdu; e++) {
            api.addEducation();
        }

        // расставляем значения по name
        $.each(byName, function (name, values) {
            if (name === "cityId") {
                return; // города грузятся отдельно, ниже
            }
            var $el = $form.find('[name="' + name + '"]');
            if (!$el.length) {
                return;
            }
            if ($el.is("select[multiple]")) {
                $el.val(values);
            } else {
                $el.val(values[0]);
            }
        });

        $form.find("select[multiple]").multiselect("reload"); // плагин перестраивается по <select>
        $form.find("[data-tab-title]").trigger("input");      // подписи вкладок
        $("#profile-tabs").tabs("option", "active", 0);
        $(".projects-tabs").each(function () {
            $(this).tabs("option", "active", 0);
        });

        if (byName.cityId) {
            api.loadCities(byName.cityId[0]); // государство уже выставлено выше
        }
    }
});