<template>
  <div class="app-container">
    <el-form :model="query" size="small" :inline="true" label-width="72px">
      <el-form-item label="日期">
        <el-date-picker v-model="query.date" value-format="yyyy-MM-dd" type="date" placeholder="选择日期" @change="handleDateOrRoomChange" />
      </el-form-item>
      <el-form-item label="教室">
        <el-select v-model="query.classroomId" filterable clearable placeholder="选择教室" @change="handleDateOrRoomChange">
          <el-option v-for="room in classrooms" :key="room.roomId" :label="room.roomName" :value="room.roomId" />
        </el-select>
      </el-form-item>
      <el-form-item label="课程">
        <el-select v-model="query.courseKey" filterable clearable placeholder="先选择日期和教室" style="width: 360px" @change="handleCourseChange">
          <el-option v-for="course in courses" :key="courseKey(course)" :label="courseLabel(course)" :value="courseKey(course)" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" @click="getList">查询签到</el-button>
      </el-form-item>
    </el-form>

    <!-- 当前课程名单的前端筛选：不重新请求接口，不修改任何签到数据。 -->
    <el-form size="small" :inline="true" label-width="72px" class="mb8 attendance-filter-form">
      <el-form-item label="学员姓名">
        <el-input v-model.trim="query.studentName" clearable placeholder="支持模糊搜索" style="width: 180px" />
      </el-form-item>
      <el-form-item label="签到状态">
        <el-select v-model="query.attendanceStatus" clearable placeholder="全部状态" style="width: 140px">
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button icon="el-icon-refresh" @click="resetFilters">重置筛选</el-button>
      </el-form-item>
    </el-form>

    <div v-if="selectedCourse" class="course-summary mb8">
      <el-alert :title="'当前课程：' + courseLabel(selectedCourse)" type="info" :closable="false" />
      <el-button type="primary" icon="el-icon-edit" :disabled="selectedRows.length === 0" @click="handleBatchEdit">
        批量修改{{ selectedRows.length ? '（' + selectedRows.length + '）' : '' }}
      </el-button>
    </div>

    <el-table ref="attendanceTable" v-loading="loading" :data="filteredRows" border @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学员" prop="studentName" min-width="110" />
      <el-table-column label="学员ID" prop="studentId" width="100" />
      <el-table-column label="宿舍" prop="dormRoomId" width="80" />
      <el-table-column label="床位" prop="bedType" width="70" />
      <el-table-column label="座位" prop="seatNumber" width="90" />
      <el-table-column label="卡号" prop="cardNumber" min-width="115" />
      <el-table-column label="状态" width="100">
        <template slot-scope="scope">
          <el-tag :type="statusTagType(scope.row.status)">{{ formatStatus(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="签到时间" prop="signTime" width="170" />
      <!-- 来源、备注属于审计信息，当前签到管理列表不展示。 -->
      <el-table-column label="操作" width="90" fixed="right">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleEdit(scope.row)">修改</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog :title="'修改签到：' + form.studentName" :visible.sync="open" width="520px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="签到状态" prop="status">
          <el-select v-model="form.status" @change="handleStatusChange">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="needsSignTime" label="签到时间" prop="signTime">
          <el-date-picker v-model="form.signTime" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择签到时间" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="300" show-word-limit />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="open = false">取消</el-button>
        <el-button type="primary" @click="submitForm">确定</el-button>
      </div>
    </el-dialog>

    <el-dialog title="批量修改签到" :visible.sync="batchOpen" width="520px" append-to-body>
      <el-alert :title="'已选择 ' + selectedRows.length + ' 名学员，将统一修改签到状态'" type="info" :closable="false" class="mb8" />
      <el-form ref="batchForm" :model="batchForm" :rules="rules" label-width="90px">
        <el-form-item label="签到状态" prop="status">
          <el-select v-model="batchForm.status" placeholder="请选择签到状态" @change="handleBatchStatusChange">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="batchNeedsSignTime" label="签到时间" prop="signTime">
          <el-date-picker v-model="batchForm.signTime" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择签到时间" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="batchForm.remark" type="textarea" :rows="3" maxlength="300" show-word-limit />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="batchOpen = false">取消</el-button>
        <el-button type="primary" @click="submitBatchForm">确定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listAttendanceClassrooms, listAttendanceCourses, listAttendance, manualUpdateAttendance, manualBatchUpdateAttendance } from '@/api/projects/attendance'

export default {
  name: 'Attendance',
  data() {
    return {
      loading: false,
      open: false,
      batchOpen: false,
      classrooms: [],
      courses: [],
      rows: [],
      selectedRows: [],
      query: {
        date: this.parseTime(new Date(), '{y}-{m}-{d}'), classroomId: undefined, courseKey: undefined,
        studentName: '', attendanceStatus: undefined
      },
      selectedCourse: undefined,
      form: {},
      batchForm: {},
      statusOptions: [
        { value: '0', label: '未签到' }, { value: '1', label: '已签到' },
        { value: '2', label: '迟到' }, { value: '3', label: '请假' }, { value: '4', label: '手动补签' }
      ],
      rules: { status: [{ required: true, message: '请选择签到状态', trigger: 'change' }] }
    }
  },
  computed: {
    needsSignTime() { return this.form.status !== '0' && this.form.status !== '3' },
    batchNeedsSignTime() { return this.batchForm.status !== '0' && this.batchForm.status !== '3' },
    filteredRows() {
      const keyword = (this.query.studentName || '').trim().toLowerCase()
      return this.rows.filter(row => {
        const nameMatched = !keyword || String(row.studentName || '').toLowerCase().includes(keyword)
        const statusMatched = !this.query.attendanceStatus || String(row.status || '0') === this.query.attendanceStatus
        return nameMatched && statusMatched
      })
    }
  },
  created() { this.getClassrooms() },
  methods: {
    getClassrooms() {
      listAttendanceClassrooms().then(response => { this.classrooms = response.data || [] })
    },
    handleDateOrRoomChange() {
      this.query.courseKey = undefined; this.selectedCourse = undefined; this.courses = []; this.rows = []; this.selectedRows = []
      this.resetFilters()
      if (!this.query.date || !this.query.classroomId) return
      listAttendanceCourses({ beginDate: this.query.date, endDate: this.query.date, classroomId: this.query.classroomId })
        .then(response => { this.courses = response.data || [] })
    },
    courseKey(course) { return String(course.courseId) + '_' + String(course.classId) },
    courseLabel(course) {
      return (course.courseTime || '') + '｜' + (course.couresName || course.courseName || '未命名课程') + '｜' + (course.className || '')
    },
    handleCourseChange(value) {
      this.selectedCourse = this.courses.find(item => this.courseKey(item) === value)
      this.rows = []; this.selectedRows = []; this.resetFilters()
      if (this.selectedCourse) this.getList()
    },
    resetFilters() {
      this.query.studentName = ''
      this.query.attendanceStatus = undefined
    },
    formatStatus(status) {
      const item = this.statusOptions.find(option => option.value === String(status || '0'))
      return item ? item.label : '未签到'
    },
    statusTagType(status) {
      const value = String(status || '0')
      if (value === '1' || value === '4') return 'success'
      if (value === '2') return 'warning'
      if (value === '3') return 'info'
      return 'danger'
    },
    getList() {
      if (!this.selectedCourse) { this.$modal.msgWarning('请先选择课程'); return }
      this.loading = true
      listAttendance({
        courseId: this.selectedCourse.courseId,
        classId: this.selectedCourse.classId,
        classroomId: this.query.classroomId
      }).then(response => {
        this.rows = response.data || []
        this.selectedRows = []
        this.$nextTick(() => {
          if (this.$refs.attendanceTable) this.$refs.attendanceTable.clearSelection()
        })
      }).finally(() => { this.loading = false })
    },
    handleSelectionChange(rows) {
      this.selectedRows = rows
    },
    handleEdit(row) {
      this.form = {
        studentId: row.studentId, studentName: row.studentName, status: row.status || '0',
        // Kingbase 的 timestamp 可能返回“yyyy-MM-dd HH:mm:ss.0”；提交前统一为接口约定格式。
        signTime: this.normalizeDateTime(row.signTime) || this.parseTime(new Date(), '{y}-{m}-{d} {h}:{i}:{s}'),
        remark: row.remark || ''
      }
      this.open = true
    },
    handleStatusChange() {
      if (this.needsSignTime && !this.form.signTime) this.form.signTime = this.parseTime(new Date(), '{y}-{m}-{d} {h}:{i}:{s}')
    },
    handleBatchEdit() {
      if (!this.selectedRows.length) { this.$modal.msgWarning('请先选择学员'); return }
      this.batchForm = {
        status: undefined,
        signTime: this.parseTime(new Date(), '{y}-{m}-{d} {h}:{i}:{s}'),
        remark: ''
      }
      this.batchOpen = true
      this.$nextTick(() => { if (this.$refs.batchForm) this.$refs.batchForm.clearValidate() })
    },
    handleBatchStatusChange() {
      if (this.batchNeedsSignTime && !this.batchForm.signTime) this.batchForm.signTime = this.parseTime(new Date(), '{y}-{m}-{d} {h}:{i}:{s}')
    },
    submitForm() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        manualUpdateAttendance({
          courseId: this.selectedCourse.courseId, classId: this.selectedCourse.classId,
          classroomId: this.query.classroomId, studentId: this.form.studentId,
          status: this.form.status,
          signTime: this.needsSignTime ? this.normalizeDateTime(this.form.signTime) : null,
          remark: this.form.remark
        }).then(() => {
          this.$modal.msgSuccess('签到信息已保存，并已刷新该教室在线终端')
          this.open = false; this.getList()
        })
      })
    },
    submitBatchForm() {
      this.$refs.batchForm.validate(valid => {
        if (!valid) return
        manualBatchUpdateAttendance({
          courseId: this.selectedCourse.courseId,
          classId: this.selectedCourse.classId,
          classroomId: this.query.classroomId,
          studentIds: this.selectedRows.map(row => row.studentId),
          status: this.batchForm.status,
          signTime: this.batchNeedsSignTime ? this.normalizeDateTime(this.batchForm.signTime) : null,
          remark: this.batchForm.remark
        }).then(() => {
          this.$modal.msgSuccess('已批量保存签到信息，并已刷新该教室在线终端')
          this.batchOpen = false
          this.getList()
        })
      })
    },
    /** 将数据库返回值或日期组件值规范为后端要求的 yyyy-MM-dd HH:mm:ss。 */
    normalizeDateTime(value) {
      if (!value) return ''
      const matched = String(value).trim().match(/^(\d{4}-\d{2}-\d{2})[ T](\d{2}:\d{2}:\d{2})/)
      return matched ? matched[1] + ' ' + matched[2] : String(value).trim()
    }
  }
}
</script>

<style scoped>
.course-summary {
  display: flex;
  align-items: center;
  gap: 10px;
}

.course-summary .el-alert {
  flex: 1;
}

/* 第二行筛选条件与第一行“日期”筛选从相同位置开始。 */
.attendance-filter-form {
  margin-left: 34px;
}
</style>
