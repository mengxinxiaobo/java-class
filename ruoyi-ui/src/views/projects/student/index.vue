<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="true" label-width="80px">
      <el-form-item label="学员姓名" prop="studentName">
        <query-autocomplete
          v-model="queryParams.studentName"
          :fetcher="listStudent"
          query-field="studentName"
          label-field="studentName"
          :extra-fields="['groupName']"
          placeholder="请输入学员姓名"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="所属班级" prop="classId">
        <el-select v-model="queryParams.classId" placeholder="请选择班级" clearable filterable>
          <el-option v-for="c in classOptions" :key="c.classId" :label="c.className" :value="c.classId" />
        </el-select>
      </el-form-item>
      <el-form-item label="小组" prop="groupId">
        <el-select v-model="queryParams.groupId" placeholder="请先选择班级" clearable filterable :disabled="!queryParams.classId">
          <el-option v-for="g in queryGroupOptions" :key="g.groupId" :label="g.groupName" :value="g.groupId" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['projects:student:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['projects:student:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['projects:student:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['projects:student:export']">导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-refresh" size="mini" :loading="syncLoading" @click="handleExternalSyncFull" v-hasPermi="['projects:student:edit']">同步数据</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="studentList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学员ID" align="center" prop="studentId" width="130" />
      <el-table-column label="学员姓名" align="center" prop="studentName" width="140" show-overflow-tooltip />
      <el-table-column label="所属班级" align="center" prop="classId" min-width="360" show-overflow-tooltip>
        <template slot-scope="scope">
          <span class="student-class-name">{{ classNameMap[scope.row.classId] || scope.row.classId }}</span>
        </template>
      </el-table-column>
      <el-table-column label="真实座号" align="center" prop="seatNumber" width="110" show-overflow-tooltip>
        <template slot-scope="scope">
          <span>{{ scope.row.seatNumber || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="座位" align="center" width="100">
        <template slot-scope="scope">
          <span v-if="scope.row.seatRow && scope.row.seatCol">{{ scope.row.seatRow }}排{{ scope.row.seatCol }}列</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="小组" align="center" prop="groupName" width="100" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['projects:student:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['projects:student:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>

    <el-dialog :title="title" :visible.sync="open" width="550px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="学员姓名" prop="studentName">
          <el-input v-model="form.studentName" placeholder="请输入学员姓名" />
        </el-form-item>
        <el-form-item label="所属班级" prop="classId">
          <el-select v-model="form.classId" placeholder="请选择班级" clearable style="width:100%">
            <el-option v-for="c in classOptions" :key="c.classId" :label="c.className" :value="c.classId" />
          </el-select>
        </el-form-item>
        <el-form-item label="座位排号" prop="seatRow">
          <el-input-number v-model="form.seatRow" :min="1" :max="30" placeholder="排号" style="width:100%" />
        </el-form-item>
        <el-form-item label="座位列号" prop="seatCol">
          <el-input-number v-model="form.seatCol" :min="1" :max="30" placeholder="列号" style="width:100%" />
        </el-form-item>
        <el-form-item label="真实座号" prop="seatNumber">
          <el-input v-model="form.seatNumber" placeholder="请输入真实座号，如 17-14">
            <template slot="append">行-列</template>
          </el-input>
        </el-form-item>
        <el-form-item label="所选小组" prop="groupId">
          <el-select v-model="form.groupId" placeholder="请选择小组" clearable filterable style="width:100%" @change="handleGroupChange">
            <el-option v-for="g in groupOptions" :key="g.groupId" :label="g.groupName" :value="g.groupId" />
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
    <el-dialog title="同步外部数据" :visible.sync="syncOpen" width="520px" append-to-body :close-on-click-modal="false">
      <el-form ref="syncForm" :model="syncForm" :rules="syncRules" label-width="100px" size="small">
        <el-form-item label="开始日期" prop="beginDate">
          <el-date-picker v-model="syncForm.beginDate" type="date" value-format="yyyy-MM-dd" placeholder="请选择开始日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="结束日期" prop="endDate">
          <el-date-picker v-model="syncForm.endDate" type="date" value-format="yyyy-MM-dd" placeholder="请选择结束日期" style="width: 100%" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="syncOpen = false">取 消</el-button>
        <el-button type="primary" :loading="syncLoading" @click="submitExternalSyncFull">开始同步</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listStudent, getStudent, delStudent, addStudent, updateStudent, syncExternalStudentSeats, syncExternalStudentSeatsByClass, syncExternalStudentCardsByClass, syncExternalClassrooms, syncExternalCourseSchedule } from "@/api/projects/student"
import { listClass } from "@/api/projects/classInfo"
import { listClassGroup } from "@/api/projects/classGroup"
import QueryAutocomplete from "@/components/QueryAutocomplete"

export default {
  name: "Student",
  components: { QueryAutocomplete },
  data() {
    const validateSeatNumber = (rule, value, callback) => {
      if (!value) {
        callback()
        return
      }
      const text = String(value).trim()
      if (/^\d+\s*[-－—–]\s*\d+$/.test(text)) {
        callback()
        return
      }
      callback(new Error("真实座号格式应为 行-列，例如 17-14"))
    }
    return {
      loading: true, ids: [], single: true, multiple: true, showSearch: true,
      total: 0, studentList: [], title: "", open: false,
      classOptions: [],
      classNameMap: {},
      groupOptions: [],
      queryGroupOptions: [],
      queryParams: { pageNum: 1, pageSize: 10, studentName: null, classId: null, groupId: null },
      syncLoading: false,
      syncOpen: false,
      syncForm: { beginDate: null, endDate: null },
      form: {},
      rules: {
        studentName: [{ required: true, message: "学员姓名不能为空", trigger: "blur" }],
        seatNumber: [{ validator: validateSeatNumber, trigger: "blur" }]
      },
      syncRules: {
        beginDate: [{ required: true, message: "请选择开始日期", trigger: "change" }],
        endDate: [{ required: true, message: "请选择结束日期", trigger: "change" }]
      }
    }
  },
  watch: {
    'form.classId': function(newVal) {
      if (newVal) {
        listClassGroup({ classId: newVal }).then(response => {
          this.groupOptions = response.rows || []
          if (this.form.groupId && !this.groupOptions.some(g => g.groupId === this.form.groupId)) {
            this.form.groupId = null
            this.form.groupCode = null
            this.form.groupName = null
          }
          if (!this.form.studentId && !this.form.groupId) {
            this.applyDefaultGroup()
          }
        })
      } else {
        this.groupOptions = []
        this.form.groupId = null
        this.form.groupCode = null
        this.form.groupName = null
      }
    },
    'queryParams.classId': function(newVal) {
      this.queryParams.groupId = null
      if (newVal) {
        listClassGroup({ classId: newVal }).then(response => {
          this.queryGroupOptions = response.rows || []
        })
      } else {
        this.queryGroupOptions = []
      }
    }
  },
  created() {
    this.refreshPage()
  },
  activated() {
    this.refreshPage()
  },
  methods: {
    listStudent,
    refreshPage() {
      this.getClassOptions()
      this.getList()
    },
    getClassOptions() {
      listClass({ pageNum: 1, pageSize: 200 }).then(response => {
        const rows = response.rows || []
        this.classOptions = rows
        const map = {}
        rows.forEach(c => { map[c.classId] = c.className })
        this.classNameMap = map
      })
    },
    getList() {
      this.loading = true
      listStudent(this.queryParams).then(response => {
        this.studentList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    cancel() { this.open = false; this.reset() },
    reset() {
      this.form = { studentId: null, studentName: null, classId: null, seatRow: null, seatCol: null, seatNumber: null, groupId: null, groupCode: null, groupName: null, remark: null }
      this.resetForm("form")
    },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm("queryForm"); this.handleQuery() },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.studentId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() { this.reset(); this.open = true; this.title = "添加学员" },
    handleUpdate(row) {
      this.reset()
      const studentId = row.studentId || this.ids
      getStudent(studentId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改学员"
      })
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          this.handleGroupChange(this.form.groupId)
          if (this.form.studentId != null) {
            updateStudent(this.form).then(() => { this.$modal.msgSuccess("修改成功"); this.open = false; this.getList() })
          } else {
            addStudent(this.form).then(() => { this.$modal.msgSuccess("新增成功"); this.open = false; this.getList() })
          }
        }
      })
    },
    handleDelete(row) {
      const studentIds = row.studentId || this.ids
      this.$modal.confirm('是否确认删除学员编号为"' + studentIds + '"的数据项？').then(() => {
        return delStudent(studentIds)
      }).then(() => { this.getList(); this.$modal.msgSuccess("删除成功") }).catch(() => {})
    },
    handleExport() {
      this.download('projects/student/export', { ...this.queryParams }, `student_${new Date().getTime()}.xlsx`)
    },
    handleExternalSync() {
      if (!this.queryParams.classId) {
        this.$modal.msgWarning('请先选择班级，再同步学员')
        return
      }
      this.syncLoading = true
      syncExternalStudentSeatsByClass(this.queryParams.classId).then(response => {
        const inserted = response.inserted || 0
        const updated = response.updated || 0
        const skipped = response.skipped || 0
        this.$modal.msgSuccess(`同步完成：新增 ${inserted}，更新 ${updated}，跳过 ${skipped}`)
        this.getClassOptions()
        this.getList()
      }).finally(() => {
        this.syncLoading = false
      })
    },
    handleExternalSyncFull() {
      this.syncForm = {
        classId: this.queryParams.classId || null,
        beginDate: this.defaultMonthBegin(),
        endDate: this.defaultMonthEnd()
      }
      this.syncOpen = true
    },
    submitExternalSyncFull() {
      this.$refs["syncForm"].validate(valid => {
        if (!valid) return
      const params = {
        classId: this.syncForm.classId,
        beginDate: this.syncForm.beginDate,
        endDate: this.syncForm.endDate
      }
      this.syncLoading = true
      syncExternalClassrooms().then(classroomResponse => {
        const classroomIds = classroomResponse.classroomIds || []
        if (!classroomIds.length) {
          this.$modal.msgWarning('没有可同步的外部教室，请检查部门权限和外部教室校区映射')
          return
        }
        return this.syncCoursesByClassrooms(classroomIds, params).then(courseResponses => {
          const classRooms = this.collectClassRooms(courseResponses, params.classId)
          if (!classRooms.length) {
            this.$modal.msgWarning('当前日期范围内没有同步到符合条件的班级课表，无法继续同步学员')
            return
          }
          return this.syncSeatsAndCards(classRooms).then(detail => {
            this.syncOpen = false
            this.getClassOptions()
            this.getList()
            this.$modal.msgSuccess(this.buildSyncMessage(classroomResponse, courseResponses, detail.seatResponses, detail.cardResponses))
          })
        })
      }).finally(() => {
        this.syncLoading = false
      })
      })
    },
    syncCoursesByClassrooms(classroomIds, params) {
      let chain = Promise.resolve([])
      classroomIds.forEach(classroomId => {
        chain = chain.then(list => {
          return syncExternalCourseSchedule({
            beginDate: params.beginDate,
            endDate: params.endDate,
            classroomId
          }).then(response => list.concat(response))
        })
      })
      return chain
    },
    collectClassRooms(courseResponses, selectedClassId) {
      const map = {}
      ;(courseResponses || []).forEach(response => {
        ;(response.classRooms || []).forEach(item => {
          if (!item || !item.classId || !item.classroomId) return
          if (selectedClassId && String(item.classId) !== String(selectedClassId)) return
          map[item.classroomId + '-' + item.classId] = {
            classroomId: item.classroomId,
            classId: item.classId
          }
        })
      })
      return Object.values(map)
    },
    syncSeatsAndCards(classRooms) {
      const classIds = {}
      const seatResponses = []
      let chain = Promise.resolve()
      ;(classRooms || []).forEach(item => {
        chain = chain.then(() => {
          return syncExternalStudentSeats({
            classroomId: item.classroomId,
            classId: item.classId
          }).then(response => {
            seatResponses.push(response)
            classIds[item.classId] = true
          })
        })
      })
      return chain.then(() => {
        const cardResponses = []
        let cardChain = Promise.resolve()
        Object.keys(classIds).forEach(classId => {
          cardChain = cardChain.then(() => {
            return syncExternalStudentCardsByClass(classId).then(response => {
              cardResponses.push(response)
            })
          })
        })
        return cardChain.then(() => ({ seatResponses, cardResponses }))
      })
    },
    sumResponses(responses, field) {
      if (Array.isArray(responses)) {
        return responses.reduce((total, item) => total + (Number(item && item[field]) || 0), 0)
      }
      return Number(responses && responses[field]) || 0
    },
    buildSyncMessage(classroomResponse, courseResponses, seatResponses, cardResponses) {
      const classroomChanged = (classroomResponse.inserted || 0) + (classroomResponse.updated || 0)
      const courseChanged = this.sumResponses(courseResponses, 'inserted') + this.sumResponses(courseResponses, 'updated')
      const seatChanged = this.sumResponses(seatResponses, 'inserted') + this.sumResponses(seatResponses, 'updated')
      const emptySeatCleared = this.sumResponses(seatResponses, 'emptySeatCleared')
      const cardChanged = this.sumResponses(cardResponses, 'inserted') + this.sumResponses(cardResponses, 'updated')
      return `同步完成：教室${classroomChanged}条，课表/班级${courseChanged}条，学员${seatChanged}条，空位清理${emptySeatCleared}条，房卡${cardChanged}条`
    },
    defaultMonthBegin() {
      const now = new Date()
      return this.formatDate(new Date(now.getFullYear(), now.getMonth(), 1))
    },
    defaultMonthEnd() {
      const now = new Date()
      return this.formatDate(new Date(now.getFullYear(), now.getMonth() + 1, 0))
    },
    formatDate(date) {
      const year = date.getFullYear()
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      return `${year}-${month}-${day}`
    },
    handleGroupChange(groupId) {
      const group = this.groupOptions.find(g => g.groupId === groupId)
      this.form.groupCode = group ? group.groupCode : null
      this.form.groupName = group ? group.groupName : null
    },
    applyDefaultGroup() {
      if (!this.groupOptions.length) {
        return
      }
      const groups = [...this.groupOptions].sort((a, b) => {
        const countDiff = (Number(a.studentCount) || 0) - (Number(b.studentCount) || 0)
        if (countDiff !== 0) return countDiff
        const sortDiff = (Number(a.sortNo) || 999999) - (Number(b.sortNo) || 999999)
        if (sortDiff !== 0) return sortDiff
        return String(a.groupCode).localeCompare(String(b.groupCode))
      })
      this.form.groupId = groups[0].groupId
      this.form.groupCode = groups[0].groupCode
      this.form.groupName = groups[0].groupName
    }
  }
}
</script>

<style scoped>
.student-class-name {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  vertical-align: middle;
}
</style>
